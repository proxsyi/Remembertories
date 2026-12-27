package com.proxsyi.remembertories.model;

import java.util.*;

public final class DropSafetyChecks {
    public static void main(String[] args){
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
    }
}
