package com.proxsyi.remembertories.sort;

import java.util.*;
import net.minecraft.client.gui.screens.Screen;

/** Auto-close only an Inventory that this specific sorting request opened. */
final class SortScreenOwnership {
    private record Request(Screen original,boolean openedBySort){}
    private static final Map<BackgroundSorter,Request> REQUESTS=new WeakHashMap<>();
    private SortScreenOwnership(){}
    static void request(BackgroundSorter sorter,Screen original){REQUESTS.put(sorter,new Request(original,false));}
    static boolean begin(BackgroundSorter sorter,Screen current){
        var request=REQUESTS.get(sorter);
        // If the player closed or replaced their original Inventory before sorting began, don't reopen it.
        if(request!=null&&request.original()!=null&&request.original()!=current)return false;
        REQUESTS.put(sorter,new Request(request==null?current:request.original(),current==null));
        return true;
    }
    static boolean finish(BackgroundSorter sorter){
        var request=REQUESTS.remove(sorter);
        return request!=null&&request.openedBySort();
    }
}
