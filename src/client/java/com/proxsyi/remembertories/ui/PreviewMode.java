package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.RemembertoriesClient;
import java.util.*;
public final class PreviewMode {
    private static final Set<RemembertoriesClient> ACTIVE=Collections.newSetFromMap(new WeakHashMap<>());
    public static void set(RemembertoriesClient c,boolean active){if(active)ACTIVE.add(c);else ACTIVE.remove(c);}
    public static boolean active(RemembertoriesClient c){return ACTIVE.contains(c);}
    public static void toggle(RemembertoriesClient c,int index){if(active(c))set(c,false);else {c.preview(index);set(c,true);}}
}
