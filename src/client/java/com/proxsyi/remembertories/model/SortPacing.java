package com.proxsyi.remembertories.model;
public final class SortPacing {
    private SortPacing(){}
    public static boolean delayed(InventoryPreferences.Mode mode,boolean server,boolean fallback){
        return mode==InventoryPreferences.Mode.DELAYED||mode==InventoryPreferences.Mode.AUTO&&(server||fallback);
    }
}
