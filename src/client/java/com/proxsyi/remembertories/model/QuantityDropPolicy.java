package com.proxsyi.remembertories.model;

import java.util.*;

/** Keep the selected loadout's quantities. Unknown legacy quantities use a full
 * stack per saved slot; incomplete data and protected slots never authorize drops. */
public final class QuantityDropPolicy {
    private QuantityDropPolicy() {}
    public record Excess(int slot,int count){}
    private static int number(ItemSpec item,String key,int fallback){
        for(String tag:item.tags())if(tag.startsWith(key))try{
            int n=Integer.parseInt(tag.substring(key.length()));
            if(n>0&&n<=9999)return n;
        }catch(NumberFormatException ignored){}
        return fallback;
    }
    public static boolean hasCount(ItemSpec item){return item!=null&&number(item,"remembertories:count/",0)>0;}
    public static int quantity(ItemSpec item){return item.empty()?0:number(item,"remembertories:count/",1);}
    public static List<Integer> extras(boolean enabled, InventoryPreferences p,
                                       List<ItemSpec> inventory, Set<Integer> protectedSlots){
        return surplus(enabled,p,inventory,protectedSlots).stream().map(Excess::slot).toList();
    }
    public static List<Excess> surplus(boolean enabled, InventoryPreferences p,
                                      List<ItemSpec> inventory, Set<Integer> protectedSlots){
        // The legacy body remains unreachable solely for Hotwire's loaded JVM
        // method-signature compatibility; the weighted allocator is authoritative.
        if(inventory==null)return List.of();
        if(inventory!=null)return DropAllocationMemo.surplus(enabled,p,inventory,protectedSlots);
        int n=inventory.size();
        if(!enabled||n!=InventoryPreferences.SLOT_COUNT)return List.of();
        int selected=KitSelection.selected(p,inventory);
        if(selected<0)return List.of();
        var saved=p.layouts.get(selected).slots();
        if(saved.stream().allMatch(ItemSpec::empty)||saved.stream().anyMatch(ItemSpec::incomplete))return List.of();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        // Flow allocates actual item quantities to saved slots, including overlapping
        // type matches. Prefer correct slots/highest match, then augment to avoid
        // discarding a candidate needed by a more constrained target.
        int source=2*n,sink=source+1,size=sink+1;
        int[][] capacity=new int[size][size];
        List<List<Integer>> edges=new ArrayList<>();
        for(int i=0;i<size;i++)edges.add(new ArrayList<>());
        for(int i=0;i<n;i++){
            var item=inventory.get(i);
            if(item.empty()||item.incomplete())continue;
            link(capacity,edges,source,i,quantity(item));
            final int slot=i;
            var matches=new ArrayList<Integer>();
            for(int j=0;j<n;j++)if(!saved.get(j).empty()&&(!protectedSlots.contains(i)&&!p.lockedSlots.contains(i)||i==j)&&TypeSort.score(saved.get(j),item,j)>0)matches.add(j);
            matches.sort(Comparator.<Integer>comparingInt(j->j==slot?1:0).thenComparingInt(j->TypeSort.score(saved.get(j),item,j)).reversed());
            for(int j:matches)link(capacity,edges,i,n+j,quantity(item));
        }
        for(int j=0;j<n;j++){
            var desired=saved.get(j);
            if(desired.empty())continue;
            int oldMax=1;
            for(int i=0;i<n;i++)if(capacity[i][n+j]>0)
                oldMax=Math.max(oldMax,number(inventory.get(i),"remembertories:capacity/",64));
            int wanted=StackQuantitySettings.target(desired,oldMax);
            link(capacity,edges,n+j,sink,wanted);
        }
        // Preserve correctly situated items before consuming equivalent loose stacks.
        edges.get(source).sort(Comparator.<Integer>comparingInt(i->{int best=0;for(int j=0;j<n;j++)if(capacity[i][n+j]>0)best=Math.max(best,TypeSort.score(saved.get(j),inventory.get(i),j));return best;}).thenComparingInt(i->TypeSort.score(saved.get(i),inventory.get(i),i)).reversed());
        int[][] remaining=capacity;
        for(;;){
            int[] parent=new int[size];Arrays.fill(parent,-1);parent[source]=source;
            var queue=new ArrayDeque<Integer>();queue.add(source);
            while(!queue.isEmpty()&&parent[sink]<0){
                int at=queue.remove();
                for(int next:edges.get(at))if(parent[next]<0&&remaining[at][next]>0){parent[next]=at;queue.add(next);}
            }
            if(parent[sink]<0)break;
            int flow=Integer.MAX_VALUE;
            for(int i=sink;i!=source;i=parent[i])flow=Math.min(flow,remaining[parent[i]][i]);
            for(int i=sink;i!=source;i=parent[i]){remaining[parent[i]][i]-=flow;remaining[i][parent[i]]+=flow;}
        }
        var result=new ArrayList<Excess>();
        for(int i=0;i<n;i++){
            var item=inventory.get(i);
            if(i>=37||item.empty()||item.incomplete()||protectedSlots.contains(i)||p.lockedSlots.contains(i))continue;
            int excess=remaining[source][i];
            if(excess<=0)continue;
            // Preferred-only items are independent of profile snapshots. Don't
            // discard one merely because its preferred slot isn't in the save.
            boolean savedMatch=false;
            for(int j=0;j<n;j++)if(TypeSort.score(saved.get(j),item,j)>0){savedMatch=true;break;}
            if(!savedMatch&&p.rules.stream().anyMatch(r->r.applies(ids)&&r.slots().stream().anyMatch(j->TypeSort.score(r.item(),item,j)>0)))continue;
            result.add(new Excess(i,excess));
        }
        return result;
    }
    private static void link(int[][] capacity,List<List<Integer>> edges,int from,int to,int count){
        capacity[from][to]=count;edges.get(from).add(to);edges.get(to).add(from);
    }
}
