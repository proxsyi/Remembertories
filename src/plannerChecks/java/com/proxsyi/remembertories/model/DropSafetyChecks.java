package com.proxsyi.remembertories.model;

import java.util.*;

public final class DropSafetyChecks {
    private static long oracle(int[] supply,int[] remaining,long[][] benefit,int i,int left){
        if(i==supply.length)return 0;
        if(left==0)return oracle(supply,remaining,benefit,i+1,i+1<supply.length?supply[i+1]:0);
        long best=oracle(supply,remaining,benefit,i,left-1);
        for(int j=0;j<remaining.length;j++)if(remaining[j]>0&&benefit[i][j]>0){
            remaining[j]--;best=Math.max(best,benefit[i][j]+oracle(supply,remaining,benefit,i,left-1));remaining[j]++;
        }
        return best;
    }
    private static void weightedOracle(){
        var random=new Random(17891);
        for(int trial=0;trial<80;trial++){
            int[] supply={1+random.nextInt(2),1+random.nextInt(2),1+random.nextInt(2)};
            int[] demand={1+random.nextInt(2),1+random.nextInt(2),1+random.nextInt(2),1+random.nextInt(2)};
            var weights=new long[3][4];
            for(int i=0;i<3;i++)for(int j=0;j<4;j++)weights[i][j]=random.nextInt(9);
            var result=WeightedAllocation.solve(supply,demand,weights);long actual=0;
            for(int i=0;i<3;i++)for(int j=0;j<4;j++)actual+=result[i][j]*weights[i][j];
            if(actual!=oracle(supply,demand.clone(),weights,0,supply[0]))throw new AssertionError("weighted allocation differs from exhaustive oracle");
        }
        System.out.println("PASS 80 weighted quantity assignments vs exhaustive oracle");
    }
    public static void main(String[] args){
        weightedOracle();
        var p=new InventoryPreferences();
        var saved=PlannerChecks.blank();
        var sword=PlannerChecks.item("example:dark_sword","example:swords","strong");
        var alternate=PlannerChecks.item("example:light_sword","example:swords","strong");
        var extra=PlannerChecks.item("example:fruit","example:fruit","");
        saved.set(0,sword);
        var inv=PlannerChecks.blank();inv.set(0,alternate);inv.set(1,extra);inv.set(2,extra);inv.set(3,extra);inv.set(37,extra);
        p.lockedSlots.add(1);
        Set<Integer> manual=Set.of(2);
        PlannerChecks.expect(DropPolicy.extras(true,p,inv,manual).isEmpty(),"no active loadout cannot authorize auto-drop");
        p.layouts.add(new InventoryPreferences.Layout("fixture",saved,true));
        PlannerChecks.expect(DropPolicy.extras(false,p,inv,manual).isEmpty(),"auto-drop default off protects every item");
        PlannerChecks.expect(DropPolicy.extras(true,p,inv,manual).equals(List.of(3)),
                "auto-drop preserves matched substitutes, locked, manually placed and equipped items");
        // Exact counts can span slots; do not discard a partially needed stack.
        var counted=new InventoryPreferences();
        var food=new ItemSpec("example:fruit","",Map.of(),List.of("remembertories:count/24","remembertories:capacity/64"));
        var full=new ItemSpec("example:fruit","",Map.of(),List.of("remembertories:count/64","remembertories:capacity/64"));
        var layout=PlannerChecks.blank();layout.set(0,food);layout.set(1,food);
        counted.layouts.add(new InventoryPreferences.Layout("quantity",layout,true));
        var extras=PlannerChecks.blank();extras.set(0,full);
        StackQuantitySettings.setExact(true);
        PlannerChecks.expect(QuantityDropPolicy.surplus(true,counted,extras,Set.of()).equals(List.of(new QuantityDropPolicy.Excess(0,16))),
                "partial stack retains exactly two saved quantities and drops only excess");
        StackQuantitySettings.setExact(false);
        PlannerChecks.expect(QuantityDropPolicy.surplus(true,counted,extras,Set.of()).isEmpty(),"full-stack mode retains items up to saved slot capacity");
        var ranged=new ItemSpec("example:ranged_device","",Map.of(),List.of("remembertories:type/weapons","c:tools/ranged_weapon","remembertories:capacity/1"));
        var alternateRanged=new ItemSpec("other:launcher","",Map.of(),List.of("remembertories:type/weapons","c:tools/ranged_weapon","remembertories:capacity/1"));
        var melee=new ItemSpec("example:blade","",Map.of(),List.of("remembertories:type/weapons","c:tools/melee_weapon","remembertories:capacity/1"));
        var weapons=new InventoryPreferences();var weaponsSaved=PlannerChecks.blank();
        weaponsSaved.set(0,melee);weaponsSaved.set(8,ranged);weapons.layouts.add(new InventoryPreferences.Layout("Roles",weaponsSaved,true));
        var mixed=PlannerChecks.blank();mixed.set(0,melee);mixed.set(8,alternateRanged);mixed.set(10,ranged);mixed.set(11,melee);
        PlannerChecks.expect(TypeSort.score(ranged,melee,8)==0&&TypeSort.score(ranged,alternateRanged,8)>0&&
            QuantityDropPolicy.extras(true,weapons,mixed,Set.of()).equals(List.of(8,11))&&
            SlotPlanner.next(weapons,mixed).orElseThrow().equals(new SlotPlanner.Swap(10,8)),
            "exact original beats in-slot role substitute while melee cannot fill ranged, and unused items drop");
    }
}
