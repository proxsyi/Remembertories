package com.proxsyi.remembertories.model;

import java.util.*;
import java.util.function.BiPredicate;

/** Build one complete cursor path. Each displaced assigned item goes straight to its destination. */
public final class DirectChainPlanner {
    private DirectChainPlanner(){}
    public static Map<Integer,ItemSpec> targets(InventoryPreferences prefs,List<ItemSpec> slots,BiPredicate<Integer,Integer> eligible){
        return Collections.unmodifiableMap(PolicyTargets.resolve(prefs,slots,eligible));
    }
    /**
     * Each item is referenced by its original slot. legal(itemOrigin,destination) must
     * validate the whole stack and the original occupant (except the now-empty source).
     */
    public static List<Integer> plan(SlotPlanner.Swap first,List<ItemSpec> slots,Map<Integer,ItemSpec> targets,
                                     Set<Integer> locked,BiPredicate<Integer,Integer> legal){
        int source=first.source(),target=first.target();
        if(source==target||source<0||target<0||source>=slots.size()||target>=slots.size()||
            locked.contains(source)||locked.contains(target)||slots.get(source).empty()||!legal.test(source,target))return List.of();
        var path=new ArrayList<Integer>();path.add(source);path.add(target);
        if(slots.get(target).empty())return List.copyOf(path);
        var used=new HashSet<Integer>();used.add(source);used.add(target);
        // A bounded search tries assigned destinations before the original, now empty, slot.
        // No arbitrary temporary slot or drop is ever introduced.
        int[] remaining={512};
        return extend(target,source,slots,targets,locked,legal,used,path,remaining)?List.copyOf(path):List.of();
    }
    private static boolean extend(int carried,int hole,List<ItemSpec> slots,Map<Integer,ItemSpec> targets,
                                  Set<Integer> locked,BiPredicate<Integer,Integer> legal,Set<Integer> used,
                                  List<Integer> path,int[] remaining){
        if(remaining[0]--<=0)return false;
        ItemSpec item=slots.get(carried);
        var choices=new ArrayList<Integer>();
        for(var entry:targets.entrySet()){
            int dest=entry.getKey();
            if(dest<0||dest>=slots.size()||locked.contains(dest)||dest==carried||(used.contains(dest)&&dest!=hole)||!legal.test(carried,dest))continue;
            int score=TypeSort.score(entry.getValue(),item,dest);
            int current=dest==hole?0:TypeSort.score(entry.getValue(),slots.get(dest),dest);
            if(score>current)choices.add(dest);
        }
        choices.sort(Comparator.<Integer>comparingInt(d->TypeSort.score(targets.get(d),item,d)).reversed());
        for(int dest:choices){
            path.add(dest);
            if(dest==hole||slots.get(dest).empty())return true;
            used.add(dest);
            if(extend(dest,hole,slots,targets,locked,legal,used,path,remaining))return true;
            used.remove(dest);path.removeLast();
        }
        // If the displaced item has no feasible assigned destination, return it to the original hole.
        if(legal.test(carried,hole)){path.add(hole);return true;}
        return false;
    }
}
