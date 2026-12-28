package com.proxsyi.remembertories.sort;

import java.util.*;
import com.proxsyi.remembertories.model.VisibleModeSettings;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.mixin.MousePositionAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/** User-triggered visual feedback for ordinary, non-dropping menu clicks. */
final class VisibleSort {
    private static final long MOVE_NANOS=150_000_000L, CLICK_NANOS=180_000_000L;
    private static final class Run {
        final LocalPlayer owner;
        final InventoryScreen screen;
        Slot pointed,target,clicked;
        double x,y,fromX,fromY,toX,toY;
        long movementStart,clickTime;
        boolean cursorOwned,moving,interrupted;
        Run(LocalPlayer owner,InventoryScreen screen){this.owner=owner;this.screen=screen;}
    }
    private static final Map<BackgroundSorter,Run> RUNS=new WeakHashMap<>();
    private static final Set<InventoryScreen> HOOKED=Collections.newSetFromMap(new WeakHashMap<>());
    static boolean begin(BackgroundSorter sorter,Minecraft client,boolean requestedVisible){
        if(!requestedVisible)return true;
        var player=client.player;
        if(player==null||client.gameMode==null||!player.isAlive()||player.isSpectator()||player.hasInfiniteMaterials()||
                player.containerMenu!=player.inventoryMenu||!player.inventoryMenu.getCarried().isEmpty()||
                player.isUsingItem())return false;
        var current=client.gui.screen();
        if(current!=null&&!(current instanceof InventoryScreen))return false;
        if(!SortScreenOwnership.begin(sorter,current))return false;
        var inventory=current instanceof InventoryScreen inv?inv:new InventoryScreen(player);
        RUNS.put(sorter,new Run(player,inventory));
        if(current!=inventory)client.gui.setScreen(inventory);
        if(client.gui.screen()!=inventory){RUNS.remove(sorter);return false;}
        inventory.clearFocus();
        VisibleInputGate.install(inventory,sorter);
        if(HOOKED.add(inventory)){
            ScreenEvents.afterForeground(inventory).register((s,g,mx,my,d)->render(sorter,client,g));
            ScreenEvents.remove(inventory).register(s->HOOKED.remove(inventory));
        }
        return true;
    }
    static boolean active(BackgroundSorter sorter){return RUNS.containsKey(sorter);}
    static boolean valid(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.get(sorter);
        return run==null||!run.interrupted&&run.owner==client.player&&run.screen==client.gui.screen()&&run.owner.isAlive()&&client.isWindowActive();
    }
    static boolean ready(BackgroundSorter sorter){var run=RUNS.get(sorter);return run==null||!run.moving;}
    static void interrupt(BackgroundSorter sorter){var run=RUNS.get(sorter);if(run!=null)run.interrupted=true;}
    /** Animate the native cursor on render frames before allowing the menu action. */
    static boolean point(BackgroundSorter sorter,Minecraft client,Slot slot){
        var run=RUNS.get(sorter);
        if(run==null)return true;
        var window=client.getWindow();
        if(!valid(sorter,client)||!window.isFocused()||client.mouseHandler.isMouseGrabbed()||!pointerStillOwned(sorter,client))return false;
        if(run.moving&&run.target==slot||!run.moving&&run.pointed==slot)return true;
        var g=(ContainerScreenAccessor)run.screen;
        double gx=g.remembertoriesLeft()+slot.x+8.0,gy=g.remembertoriesTop()+slot.y+8.0;
        if(gx<0||gy<0||gx>=window.getGuiScaledWidth()||gy>=window.getGuiScaledHeight())return false;
        var position=run.cursorOwned&&!VisibleModeSettings.interruptible()?new double[]{run.x,run.y}:NativeCursor.position(window);
        if(!Double.isFinite(position[0])||!Double.isFinite(position[1]))return false;
        // After opening an inventory the native pointer can still be outside
        // the viewport. Start at the nearest edge on an explicit sort request.
        // Interruptible mode yields when the player moves the pointer.
        if(!run.cursorOwned&&(position[0]<0||position[1]<0||position[0]>=window.getScreenWidth()||position[1]>=window.getScreenHeight())){
            position[0]=Math.clamp(position[0],0.0,window.getScreenWidth()-1.0);
            position[1]=Math.clamp(position[1],0.0,window.getScreenHeight()-1.0);
            NativeCursor.point(window,position[0],position[1]);
        }
        run.x=run.fromX=position[0];run.y=run.fromY=position[1];
        var mouse=(MousePositionAccessor)client.mouseHandler;
        mouse.remembertoriesX(run.x);mouse.remembertoriesY(run.y);
        run.toX=gx*window.getScreenWidth()/window.getGuiScaledWidth();
        run.toY=gy*window.getScreenHeight()/window.getGuiScaledHeight();
        run.target=slot;run.pointed=null;run.movementStart=System.nanoTime();
        run.cursorOwned=true;run.moving=true;return true;
    }
    static boolean pointed(BackgroundSorter sorter,Slot slot){
        var run=RUNS.get(sorter);return run!=null&&!run.moving&&run.pointed==slot;
    }
    static boolean pointerStillOwned(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.get(sorter);
        if(run==null||!run.cursorOwned||!VisibleModeSettings.interruptible())return true;
        var w=client.getWindow();
        double x=client.mouseHandler.getScaledXPos(w)*w.getScreenWidth()/w.getGuiScaledWidth();
        double y=client.mouseHandler.getScaledYPos(w)*w.getScreenHeight()/w.getGuiScaledHeight();
        return Math.abs(x-run.x)<=3&&Math.abs(y-run.y)<=3&&NativeCursor.at(w,run.x,run.y);
    }
    static void clicked(BackgroundSorter sorter,Slot slot){
        var run=RUNS.get(sorter);
        if(run!=null){run.clicked=slot;run.clickTime=System.nanoTime();}
    }
    private static void render(BackgroundSorter sorter,Minecraft client,GuiGraphicsExtractor graphics){
        var run=RUNS.get(sorter);if(run==null)return;
        if(!valid(sorter,client)||!client.getWindow().isFocused()||client.mouseHandler.isMouseGrabbed()||!pointerStillOwned(sorter,client)){
            run.interrupted=true;return;
        }
        long now=System.nanoTime();
        if(run.moving){
            double t=Math.clamp((now-run.movementStart)/(double)MOVE_NANOS,0,1);
            // Fixed cubic easing makes the UI transition readable, not a simulated user.
            double ease=t*t*(3-2*t);
            run.x=run.fromX+(run.toX-run.fromX)*ease;
            run.y=run.fromY+(run.toY-run.fromY)*ease;
            NativeCursor.point(client.getWindow(),run.x,run.y);
            var mouse=(MousePositionAccessor)client.mouseHandler;
            mouse.remembertoriesX(run.x);mouse.remembertoriesY(run.y);
            if(t>=1){run.moving=false;run.pointed=run.target;}
        }
        if(!run.moving&&run.cursorOwned&&!VisibleModeSettings.interruptible()&&!NativeCursor.at(client.getWindow(),run.x,run.y)){
            NativeCursor.point(client.getWindow(),run.x,run.y);
            var mouse=(MousePositionAccessor)client.mouseHandler;
            mouse.remembertoriesX(run.x);mouse.remembertoriesY(run.y);
        }
        if(!com.proxsyi.remembertories.ui.PresentationMode.active()&&run.clicked!=null&&now-run.clickTime<CLICK_NANOS){
            var g=(ContainerScreenAccessor)run.screen;
            int x=g.remembertoriesLeft()+run.clicked.x,y=g.remembertoriesTop()+run.clicked.y;
            int alpha=(int)(160*(1-(now-run.clickTime)/(double)CLICK_NANOS));
            int color=(alpha<<24)|0xFFFFFF;
            graphics.nextStratum();
            graphics.fill(x-1,y-1,x+17,y+1,color);graphics.fill(x-1,y+15,x+17,y+17,color);
            graphics.fill(x-1,y+1,x+1,y+15,color);graphics.fill(x+15,y+1,x+17,y+15,color);
        }
    }
    static void cancel(BackgroundSorter sorter){
        var run=RUNS.remove(sorter);var client=Minecraft.getInstance();
        SortScreenOwnership.finish(sorter);
        if(run!=null&&run.owner==client.player)MovementBindings.restoreHeld(client);
    }
    static void complete(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.remove(sorter);boolean autoClose=SortScreenOwnership.finish(sorter);
        if(autoClose&&run!=null&&run.owner==client.player&&run.screen==client.gui.screen()&&run.owner.isAlive()&&run.owner.inventoryMenu.getCarried().isEmpty())
            {run.screen.onClose();MovementBindings.restoreHeld(client);}
    }
}
