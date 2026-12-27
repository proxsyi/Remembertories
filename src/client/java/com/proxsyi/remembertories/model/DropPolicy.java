package com.proxsyi.remembertories.model;

import java.util.*;

/** Pure allowlist: an enabled saved loadout is required before any automatic drop. */
public final class DropPolicy {
    private DropPolicy() {}
    public static List<Integer> extras(boolean enabled, InventoryPreferences p,
                                       List<ItemSpec> inventory, Set<Integer> protectedSlots){
        if(!enabled || inventory.size()!=InventoryPreferences.SLOT_COUNT)return List.of();
        Map<ItemSpec,Integer> allowed=new HashMap<>();
        for(var layout:p.layouts)if(layout.enabled())for(int i=0;i<layout.slots().size();i++){var item=layout.slots().get(i);if(!item.empty()){Integer prior=allowed.get(item);if(prior==null||!(prior<9||prior>=36))allowed.put(item,i);}}
        if(allowed.isEmpty())return List.of();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        for(var rule:p.rules)if(rule.applies(ids))allowed.putIfAbsent(rule.item(),rule.slots().getFirst());
        var extras=new ArrayList<Integer>();
        for(int i=0;i<inventory.size();i++){
            var item=inventory.get(i);
            if(i>=37||item.empty()||item.incomplete()||protectedSlots.contains(i)||p.lockedSlots.contains(i))continue;
            boolean wanted=false;
            for(var entry:allowed.entrySet())if(TypeSort.score(entry.getKey(),item,entry.getValue())>0){wanted=true;break;}
            if(!wanted)extras.add(i);
        }
        return extras;
    }
}
