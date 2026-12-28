package com.proxsyi.remembertories.model;
import java.util.*;

/** Reuse the exact same immutable inventory observation across drop and sort
 * planning; changes to counts, profile, policies or locked slots invalidate it. */
final class DropAllocationMemo {
    private DropAllocationMemo(){}
    private record Key(List<ItemSpec> inventory,List<InventoryPreferences.Layout> layouts,List<InventoryPreferences.Rule> rules,
                       Set<Integer> locked,Set<Integer> protectedSlots,int selected,boolean types,boolean exact){}
    private static Key last;
    private static List<QuantityDropPolicy.Excess> result=List.of();
    static List<QuantityDropPolicy.Excess> surplus(boolean enabled,InventoryPreferences p,List<ItemSpec> inventory,Set<Integer> protectedSlots){
        if(!enabled||inventory.size()!=InventoryPreferences.SLOT_COUNT)return List.of();
        var key=new Key(List.copyOf(inventory),List.copyOf(p.layouts),List.copyOf(p.rules),Set.copyOf(p.lockedSlots),Set.copyOf(protectedSlots),
            KitSelection.selected(p,inventory),TypeSort.enabled(),StackQuantitySettings.exact());
        if(key.equals(last))return result;
        var next=List.copyOf(WeightedDropPolicy.surplus(true,p,inventory,protectedSlots));
        last=key;result=next;return next;
    }
}
