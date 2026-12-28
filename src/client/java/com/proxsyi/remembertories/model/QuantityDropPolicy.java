package com.proxsyi.remembertories.model;

import java.util.*;

/** Keep the selected loadout's quantities. Unknown legacy quantities use a full
 * stack per saved slot; incomplete data and protected slots never authorize drops. */
public final class QuantityDropPolicy {
    private QuantityDropPolicy() {}
    public record Excess(int slot,int count){}
    private static int number(ItemSpec item,String key,int fallback){
        for(String tag:item.tags())if(tag.startsWith(key))try{
            int n=Integer.parseInt(tag.substring(key.length()));
            if(n>0&&n<=9999)return n;
        }catch(NumberFormatException ignored){}
        return fallback;
    }
    public static boolean hasCount(ItemSpec item){return item!=null&&number(item,"remembertories:count/",0)>0;}
    public static int quantity(ItemSpec item){return item.empty()?0:number(item,"remembertories:count/",1);}
    public static List<Integer> extras(boolean enabled, InventoryPreferences p,
                                       List<ItemSpec> inventory, Set<Integer> protectedSlots){
        return surplus(enabled,p,inventory,protectedSlots).stream().map(Excess::slot).toList();
    }
    public static List<Excess> surplus(boolean enabled, InventoryPreferences p,
                                      List<ItemSpec> inventory, Set<Integer> protectedSlots){
        return inventory==null ? List.of() : DropAllocationMemo.surplus(enabled,p,inventory,protectedSlots);
    }
}
