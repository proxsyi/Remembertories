package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** Fill compatible saved stacks without staging or taking reserved items. */
final class StackFillPlan {
    static Optional<SlotPlanner.Swap> next(LocalPlayer player,InventoryPreferences prefs,List<ItemSpec> items){
        var targets=DirectChainPlanner.targets(prefs,items,(a,b)->true);
        for(var target:targets.entrySet()){
            int to=target.getKey();
            if(to>=36||prefs.lockedSlots.contains(to))continue;
            for(int from=0;from<36;from++){
                if(from==to||prefs.lockedSlots.contains(from))continue;
                var swap=new SlotPlanner.Swap(from,to);
                if(!path(player,prefs,items,swap).isEmpty())return Optional.of(swap);
            }
        }
        return Optional.empty();
    }
    static List<Integer> path(LocalPlayer player,InventoryPreferences prefs,List<ItemSpec> items,SlotPlanner.Swap swap){
        int from=swap.source(),to=swap.target();
        if(from>=36||to>=36||from==to||prefs.lockedSlots.contains(from)||prefs.lockedSlots.contains(to))return List.of();
        var source=InventoryView.slot(player,from);var dest=InventoryView.slot(player,to);
        if(source==null||dest==null||!source.mayPickup(player)||!dest.mayPickup(player))return List.of();
        var a=source.getItem();var b=dest.getItem();
        if(!b.isEmpty()&&!StackCombineSettings.enabled())return List.of();
        if(a.isEmpty()||a.getMaxStackSize()<=1||!dest.mayPlace(a)||!b.isEmpty()&&!ItemStack.isSameItemSameComponents(a,b))return List.of();
        var targets=DirectChainPlanner.targets(prefs,items,(x,y)->true);
        var desired=targets.get(to);
        var own=targets.get(from);
        boolean ownMatches=own!=null&&prefs.score(own,items.get(from),from)>0;
        if(desired==null){
            // Unassigned compatible items can consolidate in-place, never at the
            // expense of a saved or preferred slot. Stable index order prevents cycling.
            if(prefs.deathRecovery||b.isEmpty()||ownMatches||from<=to||!StackCombineSettings.enabled())return List.of();
            for(var entry:targets.entrySet())if(prefs.score(entry.getValue(),items.get(from),entry.getKey())>0)return List.of();
        }else if(prefs.score(desired,items.get(from),to)<=0)return List.of();
        int limit=desired==null?dest.getMaxStackSize(a):prefs.targetCount(desired,dest.getMaxStackSize(a));
        int need=limit-b.getCount();
        if(need<=0)return List.of();
        int reserve=ownMatches?prefs.targetCount(own,source.getMaxStackSize(a)):0;
        if(ownMatches&&!prefs.deathRecovery&&!StackQuantitySettings.exact()&&!b.isEmpty()&&StackCombineSettings.enabled()){
            // In full-stack mode fill earlier assigned slots first, including
            // from later partial saved stacks, then leave the final remainder.
            var order=new ArrayList<>(targets.keySet());
            if(order.indexOf(to)>=0&&order.indexOf(to)<order.indexOf(from))reserve=0;
        }
        int n=Math.min(need,a.getCount()-reserve);
        if(n<=0)return List.of();
        // A vanilla left click can merge up to the slot capacity. Use right clicks
        // only when the saved count or donor's reserve requires a precise split.
        if(n==a.getCount()||n==dest.getMaxStackSize(a)-b.getCount()){
            return n==a.getCount()?List.of(from,to):List.of(from,to,from);
        }
        var clicks=new ArrayList<Integer>();clicks.add(from);
        for(int i=0;i<n;i++)clicks.add(~to);
        clicks.add(from);return clicks;
    }
}
