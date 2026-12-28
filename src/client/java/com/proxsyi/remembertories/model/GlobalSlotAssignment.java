package com.proxsyi.remembertories.model;

import java.util.*;
import java.util.function.BiPredicate;

/** One-to-one assignment across the whole inventory, independent of click order. */
public final class GlobalSlotAssignment {
    private GlobalSlotAssignment(){}
    private static Set<Integer> preferred(InventoryPreferences p, List<ItemSpec> inventory,Map<Integer,ItemSpec> targets){
        var ids=inventory.stream().map(ItemSpec::id).toList();var result=new HashSet<Integer>();
        for(var rule:p.rules)if(rule.applies(ids))for(int slot:rule.slots())if(rule.item().equals(targets.get(slot)))result.add(slot);
        return result;
    }
    private static Map<Integer,Integer> solve(InventoryPreferences prefs,List<ItemSpec> inventory,Map<Integer,ItemSpec> targets,
                                             BiPredicate<Integer,Integer> allowed,SlotPlanner.Swap forced){
        var preferred=preferred(prefs,inventory,targets);
        int n=inventory.size();int[] supply=new int[n],demand=new int[n];long[][] weights=new long[n][n];
        for(int i=0;i<n;i++)if(!inventory.get(i).empty()&&!inventory.get(i).incomplete()&&!prefs.lockedSlots.contains(i)&&
            (i<37||targets.containsKey(i))&&(forced==null||i!=forced.source()))supply[i]=1;
        int order=0;
        for(var target:targets.entrySet()){
            int to=target.getKey();var item=target.getValue();
            if(forced!=null&&to==forced.target()||inventory.get(to).incomplete())continue;
            demand[to]=1;
            int priority=Math.max(0,15-order++);
            for(int from=0;from<n;from++){
                if(supply[from]==0||!allowed.test(from,to))continue;
                if(from>=37&&from!=to&&!inventory.get(to).empty()&&TypeSort.score(inventory.get(from),inventory.get(to),from)==0)continue;
                int tie=preferred.contains(to)?48+priority:from==to?32+priority:priority;
                weights[from][to]=WeightedAllocation.benefit(TypeSort.score(item,inventory.get(from),to),tie);
            }
        }
        int[][] assigned=WeightedAllocation.solve(supply,demand,weights);
        Map<Integer,Integer> result=new LinkedHashMap<>();
        if(forced!=null)result.put(forced.target(),forced.source());
        for(int to:targets.keySet())for(int from=0;from<n;from++)if(assigned[from][to]>0)result.put(to,from);
        return result;
    }
    public static Optional<SlotPlanner.Swap> next(InventoryPreferences p,List<ItemSpec> inventory,BiPredicate<Integer,Integer> allowed){
        var targets=PolicyTargets.resolve(p,inventory,allowed);
        var assigned=solve(p,inventory,targets,allowed,null);
        for(var e:assigned.entrySet())if(!e.getKey().equals(e.getValue()))return Optional.of(new SlotPlanner.Swap(e.getValue(),e.getKey()));
        return Optional.empty();
    }
    /** Follow the assigned destinations of the displaced occupants, not a second greedy matcher. */
    public static List<Integer> path(SlotPlanner.Swap first,List<ItemSpec> slots,Map<Integer,ItemSpec> targets,
                                     InventoryPreferences prefs,BiPredicate<Integer,Integer> legal){
        int source=first.source(),target=first.target();
        if(source==target||prefs.lockedSlots.contains(source)||prefs.lockedSlots.contains(target)||!legal.test(source,target))return List.of();
        var assigned=solve(prefs,slots,targets,(from,to)->from==to||legal.test(from,to),first);
        Map<Integer,Integer> destinations=new HashMap<>();
        assigned.forEach((to,from)->destinations.put(from,to));
        var path=new ArrayList<Integer>();var used=new HashSet<Integer>();
        path.add(source);path.add(target);used.add(source);used.add(target);
        if(slots.get(target).empty())return List.copyOf(path);
        int carried=target;
        for(int step=0;step<slots.size();step++){
            Integer to=destinations.get(carried);
            if(to==null||to==carried||used.contains(to)&&to!=source||!legal.test(carried,to)){
                if(legal.test(carried,source)){path.add(source);return List.copyOf(path);}
                return List.of();
            }
            path.add(to);
            if(to==source||slots.get(to).empty())return List.copyOf(path);
            used.add(to);carried=to;
        }
        return List.of();
    }
}
