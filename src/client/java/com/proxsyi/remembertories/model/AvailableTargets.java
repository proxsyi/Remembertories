package com.proxsyi.remembertories.model;
import java.util.*;

final class AvailableTargets {
    static Map<Integer,ItemSpec> resolve(InventoryPreferences p,List<ItemSpec> inventory){
        var ids=inventory.stream().map(ItemSpec::id).toList();
        Map<Integer,ItemSpec> result=new LinkedHashMap<>();
        for(var rule:p.rules){
            if(!rule.applies(ids))continue;
            for(int slot:rule.slots()){
                if(p.lockedSlots.contains(slot)||result.containsKey(slot))continue;
                boolean available=false;
                for(int source=0;source<inventory.size();source++){
                    if(!p.lockedSlots.contains(source)&&rule.item().match(inventory.get(source))>0){available=true;break;}
                }
                if(available)result.put(slot,rule.item());
            }
        }
        for(var layout:p.layouts){
            if(!layout.enabled())continue;
            for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
                var item=layout.slots().get(i);
                if(!item.empty()&&!p.lockedSlots.contains(i))result.putIfAbsent(i,item);
            }
        }
        return result;
    }
}
