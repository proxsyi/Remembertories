package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
final class StackMergePriority {
    static Optional<SlotPlanner.Swap> next(LocalPlayer player,InventoryPreferences prefs,List<ItemSpec> items){
        if(!StackCombineSettings.enabled())return Optional.empty();
        var targets=DirectChainPlanner.targets(prefs,items,(a,b)->true);
        var ordered=new ArrayList<>(targets.keySet());
        if(!prefs.deathRecovery)for(int i=0;i<36;i++)if(!targets.containsKey(i))ordered.add(i);
        for(int to:ordered){
            if(to>=36||prefs.lockedSlots.contains(to))continue;
            var dest=InventoryView.stack(player,to);
            if(dest.isEmpty()||dest.getCount()>=dest.getMaxStackSize()||dest.getMaxStackSize()<=1)continue;
            for(int from=0;from<36;from++){
                if(from==to||prefs.lockedSlots.contains(from))continue;
                var source=InventoryView.stack(player,from);
                if(source.isEmpty()||!ItemStack.isSameItemSameComponents(source,dest))continue;
                var swap=new SlotPlanner.Swap(from,to);
                if(!StackFillPlan.path(player,prefs,items,swap).isEmpty())return Optional.of(swap);
            }
        }
        return Optional.empty();
    }
}
