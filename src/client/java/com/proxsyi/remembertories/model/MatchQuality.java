package com.proxsyi.remembertories.model;

import java.util.*;

final class MatchQuality {
    private MatchQuality() {}
    static Map<String,String> meaningful(Map<String,String> components) {
        if(!components.containsKey("minecraft:damage") && !components.containsKey("damage")) return components;
        var result=new HashMap<>(components);
        result.remove("minecraft:damage"); result.remove("damage");
        return result;
    }
}
