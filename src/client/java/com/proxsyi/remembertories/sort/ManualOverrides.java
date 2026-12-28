package com.proxsyi.remembertories.sort;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Player-authored choices take precedence over automatic layout targets. */
final class ManualOverrides {
    private static final Map<BackgroundSorter,State> STATES=new WeakHashMap<>();
    private static boolean installed;
    private static State active;
    private static final class State {
        LocalPlayer player;
        final Map<Integer,ItemStack> overrides=new HashMap<>();
        ItemStack[] last, inputBefore;
        int pendingSwap=-1, pendingTicks, quietTicks;
        boolean changed, ownsInput;
    }
    private static State state(BackgroundSorter sorter){
        return STATES.computeIfAbsent(sorter,s->new State());
    }
    static void install(){
        if(installed)return;installed=true;
        ClientTickEvents.START_CLIENT_TICK.register(client->{
            if(active==null||client.player!=active.player||client.player==null||client.gui.screen()!=null)return;
            if(client.options.keySwapOffhand.isDown()){
                active.pendingSwap=client.player.getInventory().getSelectedSlot();
                active.pendingTicks=12;
            }
        });
        ScreenEvents.AFTER_INIT.register((client,screen,w,h)->{
            if(!(screen instanceof AbstractContainerScreen<?>))return;
            ScreenMouseEvents.beforeMouseClick(screen).register((s,event)->beginInput(s,event.x(),event.y()));
            ScreenMouseEvents.afterMouseClick(screen).register((s,event,handled)->{finishInput();return handled;});
            ScreenMouseEvents.beforeMouseRelease(screen).register((s,event)->beginInput(s,event.x(),event.y()));
            ScreenMouseEvents.afterMouseRelease(screen).register((s,event,handled)->{finishInput();return handled;});
            ScreenKeyboardEvents.beforeKeyPress(screen).register((s,event)->{
                if(active==null||active.player==null)return;
                var options=client.options;
                boolean relevant=options.keySwapOffhand.matches(event)||options.keyDrop.matches(event);
                for(var key:options.keyHotbarSlots)relevant|=key.matches(event);
                if(relevant){active.inputBefore=snapshot(active.player);active.ownsInput=true;}
            });
            ScreenKeyboardEvents.afterKeyPress(screen).register((s,event)->finishInput());
        });
    }
    private static void beginInput(Screen screen,double x,double y){
        if(active==null||active.player==null)return;
        active.ownsInput=false;active.inputBefore=null;
        if(!(screen instanceof AbstractContainerScreen<?> container))return;
        var bounds=(ContainerScreenAccessor)screen;
        for(var slot:container.getMenu().slots){
            if(slot.container!=active.player.getInventory())continue;
            int sx=bounds.remembertoriesLeft()+slot.x,sy=bounds.remembertoriesTop()+slot.y;
            if(x>=sx&&x<sx+16&&y>=sy&&y<sy+16){active.ownsInput=true;active.inputBefore=snapshot(active.player);return;}
        }
    }
    private static void finishInput(){
        if(active==null||!active.ownsInput||active.inputBefore==null||active.player==null)return;
        var now=snapshot(active.player);
        for(int i=0;i<Math.min(now.length,active.inputBefore.length);i++)
            if(!sameKind(now[i],active.inputBefore[i]))mark(active,i,now[i]);
        active.last=now;active.ownsInput=false;active.inputBefore=null;
    }
    private static void mark(State s,int slot,ItemStack stack){
        s.overrides.put(slot,stack.copy());s.changed=true;
    }
    static boolean observe(BackgroundSorter sorter,Minecraft client){
        install();
        var s=state(sorter);active=s;
        var player=client.player;
        if(s.player!=player){s.player=player;s.overrides.clear();s.last=null;s.pendingSwap=-1;s.pendingTicks=0;}
        if(player==null)return false;
        var now=snapshot(player);
        s.overrides.entrySet().removeIf(e->e.getValue().isEmpty()!=now[e.getKey()].isEmpty() || (!e.getValue().isEmpty() && e.getValue().getItem()!=now[e.getKey()].getItem()));
        if(s.last!=null&&client.gui.screen()==null){
            int off=InventoryPreferences.OFFHAND;
            int selected=s.pendingTicks>0&&s.pendingSwap>=0?s.pendingSwap:player.getInventory().getSelectedSlot();
            boolean explicit=s.pendingTicks>0;
            // F-key swaps may be acknowledged by the server a few ticks later.
            boolean exchanged=!sameKind(s.last[off],now[off])&&
                sameKind(s.last[off],now[selected])&&sameKind(s.last[selected],now[off]);
            if(exchanged&&(explicit||s.quietTicks<=0)){
                mark(s,off,now[off]);mark(s,selected,now[selected]);
                s.pendingTicks=0;s.pendingSwap=-1;
            }
        }
        if(s.pendingTicks>0)s.pendingTicks--;
        if(s.quietTicks>0)s.quietTicks--;
        s.last=now;
        boolean result=s.changed;s.changed=false;
        return result || s.pendingTicks>0;
    }
    static void ownAction(BackgroundSorter sorter,LocalPlayer player){
        var s=state(sorter);s.last=snapshot(player);s.quietTicks=3;
    }
    static void reset(BackgroundSorter sorter){STATES.remove(sorter);}
    static Set<Integer> protectedSlots(BackgroundSorter sorter, InventoryPreferences prefs){
        var slots=new HashSet<>(prefs.lockedSlots);
        slots.addAll(state(sorter).overrides.keySet());return slots;
    }
    static InventoryPreferences effective(BackgroundSorter sorter,InventoryPreferences p){
        if(state(sorter).overrides.isEmpty())return p;
        var effective=new InventoryPreferences();
        effective.layouts=p.layouts;effective.rules=p.rules;effective.deathRecovery=p.deathRecovery;
        effective.lockedSlots=protectedSlots(sorter,p);
        return effective;
    }
    private static ItemStack[] snapshot(LocalPlayer player){
        var result=new ItemStack[InventoryPreferences.SLOT_COUNT];
        var previous=active!=null&&active.player==player?active.last:null;
        for(int i=0;i<result.length;i++){
            var current=InventoryView.stack(player,i);
            result[i]=previous!=null&&i<previous.length&&ItemStack.matches(previous[i],current)?previous[i]:current.copy();
        }
        return result;
    }
    private static boolean sameKind(ItemStack a,ItemStack b){
        return a.isEmpty()&&b.isEmpty() || !a.isEmpty()&&!b.isEmpty()&&ItemStack.isSameItemSameComponents(a,b);
    }
}
