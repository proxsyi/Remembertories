package com.proxsyi.remembertories.model;
import java.util.*;
/** Optional movement policy applies while selecting candidates, not after choosing a move. */
public final class SlotPlanningPolicy {
    public static Optional<SlotPlanner.Swap> unrestricted(InventoryPreferences p,List<ItemSpec> items){
        return next(p,items,(source,target)->true);
    }
    public static Optional<SlotPlanner.Swap> next(InventoryPreferences preferences, List<ItemSpec> inventory, java.util.function.BiPredicate<Integer,Integer> allowed) {
        var targets = PolicyTargets.resolve(preferences, inventory, allowed);
        Set<Integer> protectedSlots = new HashSet<>(preferences.lockedSlots);
        Set<Integer> preferredSlots=new HashSet<>();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        for(var rule:preferences.rules)if(rule.applies(ids))for(int slot:rule.slots()){
            var selected=targets.get(slot);
            if(selected!=null&&selected.equals(rule.item()))preferredSlots.add(slot);
        }
        for (var target : targets.entrySet()) {
            int slot = target.getKey();
            ItemSpec item = target.getValue();
            int best = TypeSort.score(item,inventory.get(slot),slot), source = -1;
            for (int candidate = 0; candidate < inventory.size(); candidate++) {
                if (!allowed.test(candidate,slot) || candidate == slot || inventory.get(candidate).incomplete() || inventory.get(slot).incomplete() || protectedSlots.contains(candidate) || (candidate>=37 && !targets.containsKey(candidate))) continue;
                int score = TypeSort.score(item,inventory.get(candidate),slot);
                var ownTarget=targets.get(candidate);
                // A preferred destination is allowed to refill from a lower-priority saved location.
                if (!preferredSlots.contains(slot) && ownTarget!=null && TypeSort.score(ownTarget,inventory.get(candidate),candidate)>=score && score>0) continue;
                if (candidate>=37 && !inventory.get(slot).empty() && TypeSort.score(inventory.get(candidate),inventory.get(slot),candidate)==0) continue;
                if (score > best || (score == best && source >= 0 &&
                        targets.containsKey(source) && !targets.containsKey(candidate))) {
                    best = score; source = candidate;
                }
            }
            if (source >= 0) return Optional.of(new SlotPlanner.Swap(source, slot));
            if (best > 0) protectedSlots.add(slot);
        }
        return Optional.empty();
    }
}
