package com.proxsyi.remembertories.model;

import java.util.*;

/** Material vocabulary follows the player's chosen order; unknown materials use registry stats. */
public final class EquipmentQuality {
    public static final String PREFIX="remembertories:quality/";
    private static final List<String> MATERIALS=List.of("wood","leather","chainmail","gold","copper","iron","diamond","netherite");
    private EquipmentQuality(){}
    public static int material(String id, List<String> tags){
        var words=new HashSet<>(Arrays.asList(id.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")));
        for(String t:tags)if(t.contains("repair")||t.contains("material")||t.contains("tier"))words.addAll(Arrays.asList(t.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")));
        // Wood and the conventional wooden prefix are equivalent; stone is above wood.
        if(words.contains("wooden"))words.add("wood");
        if(words.contains("golden"))words.add("gold");
        if(words.contains("chain"))words.add("chainmail");
        for(int i=MATERIALS.size()-1;i>=0;i--)if(words.contains(MATERIALS.get(i)))return (i+1)*10;
        if(words.contains("stone"))return 25;
        return -1;
    }
    public static int ranking(ItemSpec item){
        int tier=-1,ench=0,stats=0;
        boolean explicitTier=false;
        for(String tag:item.tags()){
            try{
                if(tag.startsWith(PREFIX+"tier/")){tier=Integer.parseInt(tag.substring((PREFIX+"tier/").length()));explicitTier=true;}
                else if(tag.startsWith(PREFIX+"enchant/"))ench=Integer.parseInt(tag.substring((PREFIX+"enchant/").length()));
                else if(tag.startsWith(PREFIX+"stats/"))stats=Integer.parseInt(tag.substring((PREFIX+"stats/").length()));
            }catch(NumberFormatException ignored){}
        }
        if(!explicitTier)tier=material(item.id(),item.tags());
        if(tier<0)tier=Math.clamp(stats,0,100);
        // Tier has decisive priority; meaningful enchantment levels break ties.
        return Math.clamp(tier,0,100)*60+Math.clamp(ench,0,59);
    }
}
