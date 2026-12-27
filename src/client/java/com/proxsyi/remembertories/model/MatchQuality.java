package com.proxsyi.remembertories.model;

import java.util.*;

final class MatchQuality {
    private MatchQuality() {}
    private static boolean identityKey(String key) {
        if(key.indexOf(':')>=0&&!key.startsWith("minecraft:"))return true;
        String component=key.startsWith("minecraft:")?key.substring(10):key;
        return switch(component){
            case "custom_data","custom_model_data","item_model","custom_name","item_name","lore"->true;
            default->false;
        };
    }
    static boolean hasIdentity(Map<String,String> components){
        for(String key:components.keySet())if(identityKey(key))return true;
        return false;
    }
    static boolean sameIdentity(Map<String,String> desired,Map<String,String> actual){
        for(var entry:desired.entrySet())if(identityKey(entry.getKey())&&!Objects.equals(entry.getValue(),actual.get(entry.getKey())))return false;
        for(String key:actual.keySet())if(identityKey(key)&&!desired.containsKey(key))return false;
        return true;
    }
    static Map<String,String> meaningful(Map<String,String> components) {
        if(!components.containsKey("minecraft:damage") && !components.containsKey("damage")) return components;
        var result=new HashMap<>(components);
        result.remove("minecraft:damage"); result.remove("damage");
        return result;
    }
}
