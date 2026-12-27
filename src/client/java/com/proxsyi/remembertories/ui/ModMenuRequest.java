package com.proxsyi.remembertories.ui;

/** Optional Mod Menu integration requests the normal inventory settings. */
public final class ModMenuRequest {
    private static boolean requested;
    private ModMenuRequest(){}
    public static void open(){requested=true;}
    static boolean consume(){boolean value=requested;requested=false;return value;}
}
