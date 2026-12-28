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
    static void reset(BackgroundSorter sorter){STATES.remove(sorter);DropTurn.reset(sorter);}
    static boolean tick(BackgroundSorter sorter, Minecraft client, PreferenceStore store,
                        List<ItemSpec> inventory, int ticks){
        var player=client.player;
        if(DeathRecovery.hasItems(client,store)||player==null||client.gameMode==null||store.unavailable()||player.isUsingItem()||
                !player.inventoryMenu.getCarried().isEmpty())return false;
        var p=store.get();
        KitSelection.selected(store,inventory);
        if(!DropPreferences.enabled(client,store))return false;
        var s=STATES.computeIfAbsent(sorter,k->new State());
        if(s.owner!=player){
            s.owner=player;s.attemptedSlot=-1;s.paused=false;s.lastDrop.clear();
        }
        if(s.paused||DropTurn.failed(sorter)||DropTurn.pending(sorter,player,inventory,ticks))return false;
        var protectedSlots=ManualOverrides.protectedSlots(sorter,p);
        var candidates=QuantityDropPolicy.surplus(true,p,inventory,protectedSlots);
        s.lastDrop.entrySet().removeIf(e->ticks-e.getValue()>80);
        for(var candidate:candidates){
            int i=candidate.slot();
            var item=inventory.get(i);
            var slot=InventoryView.slot(player,i);
            if(slot==null||!slot.mayPickup(player)||!InventoryView.spec(player,slot.getItem()).equals(item))continue;
            boolean whole=candidate.count()>=slot.getItem().getCount();
            // The same pointer animation and scheduling as the sorting clicks.
            if(VisibleSort.active(sorter)&&!VisibleSort.pointed(sorter,slot)){
                if(!VisibleSort.point(sorter,client,slot)){sorter.cancelForInput();return true;}
                return true;
            }
            s.attemptedSlot=i;s.attempted=item;s.checkAt=ticks+5;
            client.gameMode.handleContainerInput(player.inventoryMenu.containerId,slot.index,whole?1:0,ContainerInput.THROW,player);
            if(VisibleSort.active(sorter))VisibleSort.clicked(sorter,slot);
            ManualOverrides.ownAction(sorter,player);
            DropTurn.dropped(sorter,player,i,item,ticks);
            return true;
        }
        return false;
    }
}
