package com.proxsyi.remembertories.model;

import java.util.*;

public final class PlannerChecks {
    static ItemSpec item(String id,String tag,String enchantment){
        return new ItemSpec(id,"",enchantment.isEmpty()?Map.of():Map.of("enchantments",enchantment),List.of(tag));
    }
    static ArrayList<ItemSpec> blank(){return new ArrayList<>(Collections.nCopies(InventoryPreferences.SLOT_COUNT,ItemSpec.EMPTY));}
    static void expect(boolean ok,String title){if(!ok)throw new AssertionError(title);System.out.println("PASS "+title);}
    public static void main(String[] args){
        var best=item("example:dark_sword","example:swords","strong");
        var closest=item("example:light_sword","example:swords","strong");
        var weak=item("example:dark_sword","example:swords","");
        var p=new InventoryPreferences();
        var a=blank();a.set(0,best);
        p.layouts.add(new InventoryPreferences.Layout("First",a,true));
        var inv=blank();inv.set(0,closest);inv.set(10,weak);inv.set(11,best);
        expect(SlotPlanner.next(p,inv).orElseThrow().equals(new SlotPlanner.Swap(11,0)),"exact data match wins over substitute or different enchantments");
        inv.set(10,ItemSpec.EMPTY);inv.set(11,ItemSpec.EMPTY);inv.set(0,ItemSpec.EMPTY);inv.set(12,closest);
        expect(SlotPlanner.next(p,inv).orElseThrow().equals(new SlotPlanner.Swap(12,0)),"same family substitute uses mod namespace and tag");
        var food=item("example:fruit","example:food","");
        p.rules.add(new InventoryPreferences.Rule(food,InventoryPreferences.Condition.PRESENT,closest.id(),List.of(InventoryPreferences.OFFHAND,0)));
        p.lockedSlots.add(0);inv.set(20,food);
        expect(SlotPlanner.next(p,inv).orElseThrow().equals(new SlotPlanner.Swap(20,InventoryPreferences.OFFHAND)),"conditional offhand preference wins and never moves locked slot");
    }
}
