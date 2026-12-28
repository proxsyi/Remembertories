package com.proxsyi.remembertories.model;
import java.util.*;

/** Standard registry tag vocabulary, not item names. Modded equipment can use
 * the same common tags; unclassified items require exact or family evidence. */
final class ItemRoles {
    private ItemRoles(){}
    static Set<String> roles(ItemSpec item){
        Set<String> out=new HashSet<>();
        var t=item.tags();
        if(t.contains("c:tools/ranged_weapon")||t.contains("minecraft:enchantable/bow")||
           t.contains("minecraft:enchantable/crossbow"))out.add("ranged");
        if(t.contains("c:tools/melee_weapon")||t.contains("minecraft:enchantable/melee_weapon"))out.add("melee");
        if(ItemFamily.utility(t))out.add("mining");
        if(t.contains("minecraft:enchantable/trident")){out.add("ranged");out.add("melee");}
        return out;
    }
    static boolean compatible(ItemSpec desired,ItemSpec actual){
        var a=roles(desired);var b=roles(actual);
        return !a.isEmpty()&&!Collections.disjoint(a,b);
    }
    static boolean conflict(ItemSpec desired,ItemSpec actual){
        var a=roles(desired);var b=roles(actual);
        return !a.isEmpty()&&!b.isEmpty()&&Collections.disjoint(a,b);
    }
    static boolean selector(String category,ItemSpec actual){
        var roles=roles(actual);
        return category.equals("weapons")&&(roles.contains("ranged")||roles.contains("melee"))||
               category.equals("tools")&&roles.contains("mining");
    }
}
