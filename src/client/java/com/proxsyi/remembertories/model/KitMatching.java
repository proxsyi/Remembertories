package com.proxsyi.remembertories.model;
import java.util.*;
final class KitMatching {
    static boolean sameComposition(List<ItemSpec> a,List<ItemSpec> b){
        return a!=null&&compositionOf(a).equals(compositionOf(b));
    }
    private static Map<ItemSpec,Integer> compositionOf(List<ItemSpec> inventory){
        var counts=new HashMap<ItemSpec,Integer>();
        for(var item:inventory)if(!item.empty())counts.merge(item,1,Integer::sum);
        return counts;
    }

    static int quality(InventoryPreferences.Layout layout,List<ItemSpec> inventory){
        var desired=new ArrayList<Integer>();
        for(int i=0;i<layout.slots().size();i++)if(!layout.slots().get(i).empty())desired.add(i);
        var actual=inventory.stream().filter(item->!item.empty()).toList();
        int n=Math.max(desired.size(),actual.size());
        if(desired.isEmpty()||actual.isEmpty())return 0;
        int[][] weights=new int[n][n];
        for(int i=0;i<desired.size();i++){
            int slot=desired.get(i);
            for(int j=0;j<actual.size();j++){
                int raw=TypeSort.score(layout.slots().get(slot),actual.get(j),slot);
                weights[i][j]=raw>=100000?1000:raw>=50000?950:raw>=20000?800:raw>=10000?750:raw>0?600:0;
            }
        }
        return 2*maximumWeight(weights)/(desired.size()+actual.size());
    }

    /** Maximum-weight one-to-one matching. A flexible type match must not
     * steal an item needed by a more constrained saved slot. Padded zeros
     * represent unmatched slots. O(n^3), n <= player inventory size. */
    static int maximumWeight(int[][] weights){
        int n=weights.length;
        int[] u=new int[n+1],v=new int[n+1],p=new int[n+1],way=new int[n+1];
        for(int i=1;i<=n;i++){
            p[0]=i;
            int j0=0;
            int[] min=new int[n+1];Arrays.fill(min,Integer.MAX_VALUE);
            boolean[] used=new boolean[n+1];
            do{
                used[j0]=true;
                int i0=p[j0],delta=Integer.MAX_VALUE,j1=0;
                for(int j=1;j<=n;j++)if(!used[j]){
                    int cost=1000-weights[i0-1][j-1]-u[i0]-v[j];
                    if(cost<min[j]){min[j]=cost;way[j]=j0;}
                    if(min[j]<delta){delta=min[j];j1=j;}
                }
                for(int j=0;j<=n;j++)if(used[j]){u[p[j]]+=delta;v[j]-=delta;}else min[j]-=delta;
                j0=j1;
            }while(p[j0]!=0);
            do{int j1=way[j0];p[j0]=p[j1];j0=j1;}while(j0!=0);
        }
        int total=0;
        for(int j=1;j<=n;j++)total+=weights[p[j]-1][j-1];
        return total;
    }
}
