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
        var tiered=new ItemSpec("example:diamond_sword","",Map.of(),List.of("remembertories:type/weapons","remembertories:quality/enchant/3"));
        var tieredBetter=new ItemSpec("example:netherite_sword","",Map.of(),List.of("remembertories:type/weapons","remembertories:quality/enchant/9"));
        var selector=TypeSort.selector("weapons");
        if(TypeSort.score(selector,tieredBetter,0)<=TypeSort.score(selector,tiered,0)||TypeSort.score(tiered,tiered,0)<=TypeSort.score(tiered,tieredBetter,0))throw new AssertionError("tier fallback must rank equipment without overriding exact saved item");
        var food=item("example:fruit","example:food","");
        p.rules.add(new InventoryPreferences.Rule(food,InventoryPreferences.Condition.PRESENT,closest.id(),List.of(InventoryPreferences.OFFHAND,0)));
        p.lockedSlots.add(0);inv.set(20,food);
        expect(SlotPlanner.next(p,inv).orElseThrow().equals(new SlotPlanner.Swap(20,InventoryPreferences.OFFHAND)),"conditional offhand preference wins and never moves locked slot");
        // Server custom items can share a carrier but must never become substitutes.
        var tokenA=new ItemSpec("minecraft:paper","",Map.of("minecraft:custom_data","{token:a}","minecraft:item_model","custom:amber"),List.of());
        var tokenB=new ItemSpec("minecraft:paper","",Map.of("minecraft:custom_data","{token:b}","minecraft:item_model","custom:blue"),List.of());
        var plain=new ItemSpec("minecraft:paper","",Map.of(),List.of());
        var incomplete=new ItemSpec("minecraft:paper","",Map.of(),List.of("remembertories:incomplete-data"));
        expect(TypeSort.score(tokenA,tokenA,0)==100_000&&TypeSort.score(tokenA,tokenB,0)==0&&
               TypeSort.score(tokenA,plain,0)==0&&TypeSort.score(plain,incomplete,0)==0,
               "server custom data and models are preserved as distinct item identities");
        var cycle=blank();cycle.set(0,food);cycle.set(1,closest);cycle.set(2,best);
        var goals=new LinkedHashMap<Integer,ItemSpec>();goals.put(0,best);goals.put(1,food);goals.put(2,closest);
        var chain=DirectChainPlanner.plan(new SlotPlanner.Swap(2,0),cycle,goals,Set.of(),(from,to)->true);
        expect(chain.equals(List.of(2,0,1,2)),"three-way cycle moves every displaced item directly to its assigned slot");
        expect(DirectChainPlanner.plan(new SlotPlanner.Swap(2,0),cycle,goals,Set.of(1),(from,to)->true).equals(List.of(2,0,2)),"locked destination never used as temporary storage");
        // A consumed totem, depleted food, or broken weapon must refill from a saved backup.
        var consumable=item("example:totem","example:rescue","");
        var refills=new InventoryPreferences();
        var saved=blank();saved.set(15,consumable);saved.set(16,food);saved.set(17,best);
        refills.layouts.add(new InventoryPreferences.Layout("Backups",saved,true));
        refills.rules.add(new InventoryPreferences.Rule(consumable,InventoryPreferences.Condition.ALWAYS,"",List.of(InventoryPreferences.OFFHAND)));
        refills.rules.add(new InventoryPreferences.Rule(food,InventoryPreferences.Condition.ALWAYS,"",List.of(1)));
        refills.rules.add(new InventoryPreferences.Rule(best,InventoryPreferences.Condition.ALWAYS,"",List.of(2)));
        var used=blank();used.set(15,consumable);used.set(16,food);used.set(17,best);
        if(!SlotPlanner.next(refills,used).orElseThrow().equals(new SlotPlanner.Swap(15,InventoryPreferences.OFFHAND)))throw new AssertionError("consumed offhand must refill from correctly saved backup");
        used.set(InventoryPreferences.OFFHAND,consumable);used.set(15,ItemSpec.EMPTY);
        if(!SlotPlanner.next(refills,used).orElseThrow().equals(new SlotPlanner.Swap(16,1)))throw new AssertionError("depleted food must refill from saved backup");
        used.set(1,food);used.set(16,ItemSpec.EMPTY);
        if(!SlotPlanner.next(refills,used).orElseThrow().equals(new SlotPlanner.Swap(17,2)))throw new AssertionError("broken equipment must refill from saved backup");
    }
}
