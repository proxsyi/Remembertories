package com.proxsyi.remembertories.model;
import java.util.*;

final class PolicyTargets {
    static Map<Integer,ItemSpec> resolve(InventoryPreferences p,List<ItemSpec> inventory,java.util.function.BiPredicate<Integer,Integer> allowed){
        var ids=inventory.stream().map(ItemSpec::id).toList();
        Map<Integer,ItemSpec> result=new LinkedHashMap<>();
        for(var rule:p.rules){
            if(!rule.applies(ids))continue;
            for(int slot:rule.slots()){
                if(p.lockedSlots.contains(slot)||result.containsKey(slot))continue;
                boolean available=false;
                for(int source=0;source<inventory.size();source++){
                    if(allowed.test(source,slot)&&!p.lockedSlots.contains(source)&&p.score(rule.item(),inventory.get(source),slot)>0){available=true;break;}
                }
                if(available)result.put(slot,rule.item());
            }
        }
        int selected=p.deathRecovery?(p.layouts.isEmpty()?-1:0):KitSelection.selected(p,inventory);
        if(selected>=0){
            var layout=p.layouts.get(selected);
            for(int i=37;i<Math.min(layout.slots().size(),inventory.size());i++){
                var item=layout.slots().get(i);
                if(!item.empty()&&!p.lockedSlots.contains(i))result.putIfAbsent(i,item);
            }
            for(int i=0;i<Math.min(37,layout.slots().size());i++){
                var item=layout.slots().get(i);
                if(!item.empty()&&!p.lockedSlots.contains(i))result.putIfAbsent(i,item);
            }
        }
        return result;
    }
}
