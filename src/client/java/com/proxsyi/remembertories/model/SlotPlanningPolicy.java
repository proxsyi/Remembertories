package com.proxsyi.remembertories.model;
import java.util.*;
/** Optional movement policy applies while selecting candidates, not after choosing a move. */
public final class SlotPlanningPolicy {
    public static Optional<SlotPlanner.Swap> unrestricted(InventoryPreferences p,List<ItemSpec> items){
        return next(p,items,(source,target)->true);
    }
    public static Optional<SlotPlanner.Swap> next(InventoryPreferences preferences, List<ItemSpec> inventory, java.util.function.BiPredicate<Integer,Integer> allowed) {
        return GlobalSlotAssignment.next(preferences,inventory,allowed);
    }
}
