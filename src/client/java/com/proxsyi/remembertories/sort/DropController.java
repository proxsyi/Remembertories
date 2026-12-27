package com.proxsyi.remembertories.sort;

import com.proxsyi.remembertories.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import java.util.*;

final class DropController {
    private static final Map<BackgroundSorter,State> STATES=new WeakHashMap<>();
    private static final class State {
        LocalPlayer owner; int attemptedSlot=-1,checkAt;
        ItemSpec attempted; boolean paused;
        final Map<ItemSpec,Integer> lastDrop=new HashMap<>();
    }
    static void reset(BackgroundSorter sorter){STATES.remove(sorter);}
    static boolean tick(BackgroundSorter sorter, Minecraft client, PreferenceStore store,
                        List<ItemSpec> inventory, int ticks){
        if(!DropPreferences.enabled(client,store))return false;
        var player=client.player;
        if(player==null||client.gameMode==null||store.unavailable()||player.isUsingItem())return false;
        var s=STATES.computeIfAbsent(sorter,k->new State());
        if(s.owner!=player){
            s.owner=player;s.attemptedSlot=-1;s.paused=false;s.lastDrop.clear();
        }
        if(s.paused)return false;
        if(s.attemptedSlot>=0){
            if(ticks<s.checkAt)return true;
            if(s.attempted.equals(inventory.get(s.attemptedSlot))){
                s.paused=true;
                player.sendSystemMessage(Component.literal("Remembertories: auto-drop paused because the last drop was not confirmed."));
                return false;
            }
            s.attemptedSlot=-1;
        }
        var p=store.get();
        var protectedSlots=ManualOverrides.protectedSlots(sorter,p);
        var candidates=DropPolicy.extras(true,p,inventory,protectedSlots);
        s.lastDrop.entrySet().removeIf(e->ticks-e.getValue()>80);
        boolean waiting=false;
        for(int i:candidates){
            var item=inventory.get(i);
            if(s.lastDrop.containsKey(item)){waiting=true;continue;}
            var slot=InventoryView.slot(player,i);
            if(slot==null||!slot.mayPickup(player))continue;
            s.attemptedSlot=i;s.attempted=item;s.checkAt=ticks+5;
            s.lastDrop.put(item,ticks);
            // Vanilla throw-stack, only after explicit local opt-in. No custom packets.
            client.gameMode.handleContainerInput(player.inventoryMenu.containerId,slot.index,1,ContainerInput.THROW,player);
            ManualOverrides.ownAction(sorter,player);
            return true;
        }
        return waiting;
    }
}
