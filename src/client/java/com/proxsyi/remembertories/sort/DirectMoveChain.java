package com.proxsyi.remembertories.sort;

import java.util.*;
import com.proxsyi.remembertories.model.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;

/** Validate the complete cursor chain against the real slot and stack constraints before picking up anything. */
final class DirectMoveChain {
    static List<Integer> plan(LocalPlayer player,InventoryPreferences prefs,List<ItemSpec> specs,SlotPlanner.Swap first,boolean manual){
        Slot[] slots=InventoryView.slots(player);
        var stacks=new ItemStack[slots.length];
        for(int i=0;i<slots.length;i++)stacks[i]=slots[i]==null?ItemStack.EMPTY:slots[i].getItem();
        boolean protect=!manual&&AutoTotemSettings.blocked();
        var targets=DirectChainPlanner.targets(prefs,specs,(from,to)->{
            if(from==to||!protect)return true;
            if(to==InventoryPreferences.OFFHAND)return !stacks[from].has(DataComponents.DEATH_PROTECTION);
            if(from==InventoryPreferences.OFFHAND)return !stacks[to].has(DataComponents.DEATH_PROTECTION);
            return true;
        });
        return DirectChainPlanner.plan(first,specs,targets,prefs.lockedSlots,(from,to)->{
            Slot origin=slots[from],dest=slots[to];
            if(origin==null||dest==null||!origin.mayPickup(player)||!dest.mayPickup(player))return false;
            ItemStack held=stacks[from],occupied=to==first.source()?ItemStack.EMPTY:stacks[to];
            if(held.isEmpty()||!dest.mayPlace(held)||held.getCount()>dest.getMaxStackSize(held))return false;
            if(!occupied.isEmpty()&&ItemStack.isSameItemSameComponents(held,occupied))return false;
            return !protect||to!=InventoryPreferences.OFFHAND||!held.has(DataComponents.DEATH_PROTECTION);
        });
    }
}
