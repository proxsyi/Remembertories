package com.proxsyi.remembertories.model;
import java.util.*;
final class AutoChecks {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static int exhaustive(int[][] w,int row,int mask){
        if(row==w.length)return 0;
        int best=0;
        for(int j=0;j<w.length;j++)if((mask&(1<<j))==0)
            best=Math.max(best,w[row][j]+exhaustive(w,row+1,mask|(1<<j)));
        return best;
    }
    private static ItemSpec item(String id,String type){
        return new ItemSpec("qa:"+id,"",Map.of(),type.isEmpty()?List.of():List.of(TypeSort.PREFIX+type));
    }
    private static ArrayList<ItemSpec> inventory(ItemSpec...items){
        var result=new ArrayList<>(Collections.nCopies(InventoryPreferences.SLOT_COUNT,ItemSpec.EMPTY));
        for(int i=0;i<items.length;i++)result.set(i,items[i]);
        return result;
    }
    public static void main(String[] args){
        var random=new Random(48021);
        for(int k=0;k<300;k++){
            int n=1+random.nextInt(6);int[][] matrix=new int[n][n];
            for(int[] row:matrix)for(int j=0;j<n;j++)row[j]=random.nextInt(1001);
            check(KitMatching.maximumWeight(matrix)==exhaustive(matrix,0,0),"optimal assignment "+k);
        }
        check(KitMatching.maximumWeight(new int[][]{{950,950},{950,0}})==1900,"overlap must not steal constrained item");
        System.out.println("PASS 301 matching cases against exhaustive oracle");
        var a=item("aurora","weapons");var b=item("river","food");var c=item("ember","tools");var d=item("cloud","food");var e=item("oak","tools");
        var p=new InventoryPreferences();
        p.layouts.add(new InventoryPreferences.Layout("A",inventory(a,b,c),true));
        p.layouts.add(new InventoryPreferences.Layout("B",inventory(d,e),true));
        KitSelection.selectAuto();
        for(int k=0;k<200;k++){
            var inv=inventory(d,e);Collections.shuffle(inv,random);
            check(KitSelection.selected(p,inv)==1,"closest B independent of current slots "+k);
            inv=inventory(a,b,c);Collections.shuffle(inv,random);
            check(KitSelection.selected(p,inv)==0,"closest A independent of current slots "+k);
        }
        p.layouts.set(0,new InventoryPreferences.Layout("A",inventory(a,b,c),false));
        check(KitSelection.selected(p,inventory(a,b,c))==1,"disabled kits excluded");
        p.layouts.set(0,new InventoryPreferences.Layout("A",inventory(a,b,c),true));
        p.layouts.set(1,new InventoryPreferences.Layout("B",inventory(c,b,a),true));
        check(KitSelection.selected(p,inventory(a,b,c))==0,"tie uses priority");
        Collections.swap(p.layouts,0,1);
        check(KitSelection.selected(p,inventory(a,b,c))==0&&p.layouts.get(0).name().equals("B"),"reordered priority applies immediately");
        KitSelection.select("A");check(KitSelection.selected(p,inventory(d,e))==1,"manual profile overrides Auto");
        KitSelection.selectAuto();check(KitSelection.selected(p,inventory(a,b,c))==0,"return to Auto");
        System.out.println("PASS 405 Auto cases: mixed kits, shuffle, priority, disabled, manual and auto");
        check(CombatSettings.Mode.ON.enabled(true)&&CombatSettings.Mode.ON.enabled(false),"default pause");
        check(CombatSettings.Mode.EXCEPT_SURVIVAL.enabled(true)&&CombatSettings.Mode.EXCEPT_SURVIVAL.enabled(false),"legacy exclusion becomes enabled");
        check(!CombatSettings.Mode.OFF.enabled(true)&&!CombatSettings.Mode.OFF.enabled(false),"global off");
        System.out.println("PASS PvP preference modes");
        var preferred=new InventoryPreferences();
        var totem=item("resurrection","");var shield=item("shield","");
        preferred.rules.add(new InventoryPreferences.Rule(totem,InventoryPreferences.Condition.ALWAYS,"",List.of(36)));
        preferred.rules.add(new InventoryPreferences.Rule(shield,InventoryPreferences.Condition.ALWAYS,"",List.of(36)));
        var contents=inventory();contents.set(19,totem);contents.set(20,shield);
        var move=SlotPlanningPolicy.next(preferred,contents,(from,to)->to!=36||from!=19);
        check(move.orElseThrow().equals(new SlotPlanner.Swap(20,36)),"blocked preferred item does not suppress allowed fallback");
        check(SlotPlanner.next(preferred,contents).orElseThrow().equals(new SlotPlanner.Swap(19,36)),"unrestricted manual sort preserves preference");
        System.out.println("PASS background offhand protection preserves alternative preferred item");
        check(!SortPacing.delayed(InventoryPreferences.Mode.AUTO,false,false),"single-player Auto instant");
        check(SortPacing.delayed(InventoryPreferences.Mode.AUTO,true,false),"multiplayer Auto delayed");
        check(SortPacing.delayed(InventoryPreferences.Mode.AUTO,false,true),"single-player Auto fallback");
        check(!SortPacing.delayed(InventoryPreferences.Mode.INSTANT,true,true),"explicit Instant");
        check(SortPacing.delayed(InventoryPreferences.Mode.DELAYED,false,false),"explicit Delayed");
        System.out.println("PASS Auto pacing uses multiplayer delay and single-player instant");
        check(TooltipText.bullets("Open settings. Select a profile!").equals(List.of("Open settings.","Select a profile!")),"one sentence per line");
        check(TooltipText.bullets("Choose a delay").equals(List.of("Choose a delay.")),"single line and punctuation");
        check(TooltipText.bullets("Option: Toggle this.\n? Manual Sorting is unaffected.").equals(List.of("Option: Toggle this.","? Manual Sorting is unaffected.")),"helper prefix remains attached");
        System.out.println("PASS tooltip formatting uses one sentence per line");

    }
}
