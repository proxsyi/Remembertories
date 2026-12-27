package com.proxsyi.remembertories.sort;

import java.util.*;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.mixin.MousePositionAccessor;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/** User-triggered inventory UI: visible cursor feedback, ordinary menu swaps only. */
final class VisibleSort {
    private static final class Run {
        final LocalPlayer owner;
        final InventoryScreen screen;
        Slot pointed;
        double x,y;
        boolean cursorOwned;
        Run(LocalPlayer owner,InventoryScreen screen){this.owner=owner;this.screen=screen;}
    }
    private static final Map<BackgroundSorter, Run> RUNS=new WeakHashMap<>();
    static boolean begin(BackgroundSorter sorter,Minecraft client,boolean requestedVisible){
        if(!requestedVisible)return true;
        var player=client.player;
        if(player==null||client.gameMode==null||!player.isAlive()||player.isSpectator()||player.hasInfiniteMaterials()||
                player.containerMenu!=player.inventoryMenu||!player.inventoryMenu.getCarried().isEmpty()||
                player.isUsingItem())return false;
        var current=client.gui.screen();
        if(current instanceof InventoryScreen inventory){
            RUNS.put(sorter,new Run(player,inventory));
            return true;
        }
        if(current!=null)return false;
        var inventory=new InventoryScreen(player);
        RUNS.put(sorter,new Run(player,inventory));
        client.gui.setScreen(inventory);
        return client.gui.screen()==inventory;
    }
    static boolean active(BackgroundSorter sorter){return RUNS.containsKey(sorter);}
    static boolean valid(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.get(sorter);
        return run==null||run.owner==client.player&&run.screen==client.gui.screen()&&run.owner.isAlive()&&client.isWindowActive();
    }
    /** Point at a real slot before sending its ordinary hotbar/offhand swap. */
    static boolean point(BackgroundSorter sorter,Minecraft client,Slot slot){
        var run=RUNS.get(sorter);
        if(run==null)return true;
        var window=client.getWindow();
        if(!valid(sorter,client)||!window.isFocused()||client.mouseHandler.isMouseGrabbed())return false;
        var g=(ContainerScreenAccessor)run.screen;
        double gx=g.remembertoriesLeft()+slot.x+8.0, gy=g.remembertoriesTop()+slot.y+8.0;
        if(gx<0||gy<0||gx>=window.getGuiScaledWidth()||gy>=window.getGuiScaledHeight())return false;
        double x=gx*window.getScreenWidth()/window.getGuiScaledWidth();
        double y=gy*window.getScreenHeight()/window.getGuiScaledHeight();
        run.x=x;run.y=y;run.pointed=slot;run.cursorOwned=true;
        NativeCursor.point(window,x,y);
        // Some native window backends do not emit a mouse-moved callback after a warp.
        // Synchronize hover feedback without fabricating a click or keypress.
        var mouse=(MousePositionAccessor)client.mouseHandler;
        mouse.remembertoriesX(x);mouse.remembertoriesY(y);
        return true;
    }
    static boolean pointed(BackgroundSorter sorter,Slot slot){
        var run=RUNS.get(sorter);return run!=null&&run.pointed==slot;
    }
    /** Never retake a pointer the player has moved while the sorter was waiting. */
    static boolean pointerStillOwned(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.get(sorter);
        if(run==null||!run.cursorOwned)return true;
        return NativeCursor.at(client.getWindow(),run.x,run.y);
    }
    static void cancel(BackgroundSorter sorter){RUNS.remove(sorter);}
    static void complete(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.remove(sorter);
        if(run!=null&&run.owner==client.player&&run.screen==client.gui.screen()&&run.owner.isAlive()&&run.owner.inventoryMenu.getCarried().isEmpty())
            run.screen.onClose();
    }
}
