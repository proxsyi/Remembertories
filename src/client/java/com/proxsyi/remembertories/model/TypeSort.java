package com.proxsyi.remembertories.model;

import java.util.*;
import java.nio.file.*;

public final class TypeSort {
    public static final String PREFIX="remembertories:type/";
    private static Path file;
    private static boolean enabled=true;
    private TypeSort(){}
    public static void configure(Path path){
        if(file!=null)return;
        file=path;
        try{if(Files.exists(path))enabled=Boolean.parseBoolean(Files.readString(path).strip());}catch(Exception ignored){}
    }
    public static boolean enabled(){return enabled;}
    public static void setEnabled(boolean value){
        enabled=value;
        if(file!=null)try{Files.createDirectories(file.getParent());Files.writeString(file,Boolean.toString(value));}catch(Exception ignored){}
    }
    public static boolean isSelector(ItemSpec item){return item!=null&&item.id().startsWith(PREFIX);}
    public static ItemSpec selector(ItemSpec item){
        String type=category(item);
        return type.isEmpty()?ItemSpec.EMPTY:new ItemSpec(PREFIX+type,item.encoded(),Map.of(),List.of());
    }
    public static ItemSpec selector(String type){
        if(!List.of("food","weapons","tools","armor","armor/feet","armor/legs","armor/chest","armor/head").contains(type))return ItemSpec.EMPTY;
        return new ItemSpec(PREFIX+type,"",Map.of(),List.of());
    }
    public static String label(ItemSpec item){
        String type=category(item);
        return switch(type){case "food"->"Food";case "weapons"->"Weapons";case "tools"->"Tools";case "armor"->"Armor";case "armor/feet"->"Boots";case "armor/legs"->"Leg armor";case "armor/chest"->"Chest armor";case "armor/head"->"Head armor";default->"";};
    }
    public static String category(ItemSpec item){
        if(item==null||item.empty())return "";
        if(isSelector(item))return item.id().substring(PREFIX.length());
        for(String tag:item.tags())if(tag.startsWith(PREFIX+"armor/"))return tag.substring(PREFIX.length());
        if(ItemFamily.utility(item.tags()))return "tools";
        for(String tag:item.tags())if(tag.startsWith(PREFIX))return tag.substring(PREFIX.length());
        return "";
    }
    private static boolean accepts(String desired,String actual,int slot){
        if(desired.isEmpty()||actual.isEmpty())return false;
        if(slot>=37){
            String required=switch(slot){case 37->"armor/feet";case 38->"armor/legs";case 39->"armor/chest";case 40->"armor/head";default->"";};
            if(!actual.equals(required))return false;
        }
        return desired.equals(actual)||desired.equals("armor")&&actual.startsWith("armor/");
    }
    public static int score(ItemSpec desired,ItemSpec actual,int slot){
        if(desired.empty()||actual.empty()||desired.incomplete()||actual.incomplete())return 0;
        boolean selector=isSelector(desired);
        int exact=selector?0:desired.match(actual);
        if(exact>=100_000)return exact;
        if(!selector&&!desired.compatibleIdentity(actual))return 0;
        String category=category(desired),other=category(actual);
        boolean equipment=category.startsWith("armor")||category.equals("weapons")||category.equals("tools");
        int rank=equipment?EquipmentQuality.ranking(actual):0;
        if(selector)return (accepts(category,other,slot)||slot<37&&ItemRoles.selector(category,actual))?10_000+rank:0;
        if(exact>=50_000)return exact+rank;
        if(exact>0&&!ItemRoles.conflict(desired,actual))return 20_000+rank+Math.min(1000,exact-1000);
        if(enabled&&(category.equals("weapons")||category.equals("tools"))){
            // A concrete bow, sword or tool is not a request for any equipment
            // in its broad category. Cross-namespace alternatives need family evidence.
            if(ItemRoles.conflict(desired,actual))return 0;
            if(ItemFamily.same(desired,actual))return 20_000+rank;
            return (slot<9||slot>=36)&&ItemRoles.compatible(desired,actual)?2_000+rank:0;
        }
        if(enabled&&(slot<9||slot>=36)&&accepts(category,other,slot))return 2_000+rank;
        return 0;
    }
}
