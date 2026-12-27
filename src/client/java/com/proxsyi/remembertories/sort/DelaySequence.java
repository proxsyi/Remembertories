package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.InventoryPreferences;

/** Spacing advances predictably through the configured inclusive range. */
final class DelaySequence {
    private static final Map<BackgroundSorter,Long> STEPS=new WeakHashMap<>();
    static void reset(BackgroundSorter sorter){STEPS.remove(sorter);}
    static int next(BackgroundSorter sorter,InventoryPreferences preferences){
        long step=STEPS.getOrDefault(sorter,0L);
        STEPS.put(sorter,step+1);
        return preferences.delayForStep(step);
    }
}
