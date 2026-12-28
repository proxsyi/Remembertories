package com.proxsyi.remembertories.model;

import java.util.*;

/** Keep the selected loadout's quantities. Unknown legacy quantities use a full
 * stack per saved slot; incomplete data and protected slots never authorize drops. */
final class WeightedDropPolicy {
    private WeightedDropPolicy() {}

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
        return surplus(enabled,p,inventory,protectedSlots).stream().map(QuantityDropPolicy.Excess::slot).toList();
    }
    public static List<QuantityDropPolicy.Excess> surplus(boolean enabled, InventoryPreferences p,
                                      List<ItemSpec> inventory, Set<Integer> protectedSlots){
        int n=inventory.size();
        if(!enabled||n!=InventoryPreferences.SLOT_COUNT)return List.of();
        int selected=KitSelection.selected(p,inventory);
        if(selected<0)return List.of();
        var saved=p.layouts.get(selected).slots();
        if(saved.stream().allMatch(ItemSpec::empty)||saved.stream().anyMatch(ItemSpec::incomplete))return List.of();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        // Allocate quantity globally, with exact identities outranking compatible
        // alternatives regardless of where either item currently sits.
        int[] supply=new int[n],demand=new int[n];
        long[][] weights=new long[n][n];
        for(int i=0;i<n;i++){
            var item=inventory.get(i);
            if(item.empty()||item.incomplete())continue;
            supply[i]=quantity(item);
            for(int j=0;j<n;j++){
                if(saved.get(j).empty()||((protectedSlots.contains(i)||p.lockedSlots.contains(i))&&i!=j))continue;
                weights[i][j]=WeightedAllocation.benefit(TypeSort.score(saved.get(j),item,j),i==j?63:0);
            }
        }
        for(int j=0;j<n;j++){
            var desired=saved.get(j);if(desired.empty())continue;
            int max=1;
            for(int i=0;i<n;i++)if(weights[i][j]>0)max=Math.max(max,number(inventory.get(i),"remembertories:capacity/",64));
            demand[j]=StackQuantitySettings.target(desired,number(desired,"remembertories:capacity/",max));
        }
        var assignment=WeightedAllocation.solve(supply,demand,weights);
        var result=new ArrayList<QuantityDropPolicy.Excess>();
        for(int i=0;i<n;i++){
            var item=inventory.get(i);
            if(i>=37||item.empty()||item.incomplete()||protectedSlots.contains(i)||p.lockedSlots.contains(i))continue;
            int excess=supply[i];for(int assigned:assignment[i])excess-=assigned;
            if(excess<=0)continue;
            // Preferred-only items are independent of profile snapshots. Don't
            // discard one merely because its preferred slot isn't in the save.
            boolean savedMatch=false;
            for(int j=0;j<n;j++)if(TypeSort.score(saved.get(j),item,j)>0){savedMatch=true;break;}
            if(!savedMatch&&p.rules.stream().anyMatch(r->r.applies(ids)&&r.slots().stream().anyMatch(j->TypeSort.score(r.item(),item,j)>0)))continue;
            result.add(new QuantityDropPolicy.Excess(i,excess));
        }
        return result;
    }
    private static void link(int[][] capacity,List<List<Integer>> edges,int from,int to,int count){
        capacity[from][to]=count;edges.get(from).add(to);edges.get(to).add(from);
    }
}
