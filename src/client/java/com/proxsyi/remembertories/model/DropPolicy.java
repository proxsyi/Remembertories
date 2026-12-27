package com.proxsyi.remembertories.model;

import java.util.*;

/** Pure allowlist: an enabled saved loadout is required before any automatic drop. */
public final class DropPolicy {
    private DropPolicy() {}
    public static List<Integer> extras(boolean enabled, InventoryPreferences p,
                                       List<ItemSpec> inventory, Set<Integer> protectedSlots){
        if(!enabled || inventory.size()!=InventoryPreferences.SLOT_COUNT)return List.of();
        Set<ItemSpec> allowed=new HashSet<>();
        for(var layout:p.layouts)if(layout.enabled())for(var item:layout.slots())if(!item.empty())allowed.add(item);
        if(allowed.isEmpty())return List.of();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        for(var rule:p.rules)if(rule.applies(ids))allowed.add(rule.item());
        var extras=new ArrayList<Integer>();
        for(int i=0;i<inventory.size();i++){
            var item=inventory.get(i);
            if(item.empty()||protectedSlots.contains(i)||p.lockedSlots.contains(i))continue;
            boolean wanted=false;
            for(var wantedItem:allowed)if(wantedItem.match(item)>0){wanted=true;break;}
            if(!wanted)extras.add(i);
        }
        return extras;
    }
}
