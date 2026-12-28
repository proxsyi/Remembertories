package com.proxsyi.remembertories.model;
import java.util.*;

/** Concrete equipment is interchangeable only with an evidenced shared family.
 * Broad category selectors remain available as explicitly chosen preferences. */
public final class ItemFamily {
    private ItemFamily(){}
    public static boolean utility(List<String> tags){
        return tags.contains("c:tools/mining_tool")||tags.contains("minecraft:enchantable/mining");
    }
    public static boolean same(ItemSpec a,ItemSpec b){
        if(a.id().equals(b.id()))return true;
        if(a.match(b)>0)return true;
        // Loader-defined families (including modded ones); ignore broad role tags.
        var shared=new HashSet<>(a.tags());shared.retainAll(b.tags());
        for(String tag:shared){
            if(!tag.startsWith("c:tools/"))continue;
            String role=tag.substring("c:tools/".length());
            if(!role.isBlank()&&!Set.of("melee_weapon","ranged_weapon","mining_tool","tool","weapon").contains(role))return true;
        }
        return false;
    }
}
