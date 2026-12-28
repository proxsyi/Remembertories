package com.proxsyi.remembertories.sort;
import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import com.proxsyi.remembertories.model.ItemSpec;
/** A full move chain counts as one sort, not each cursor click. */
final class DropTurn {
    private static final Set<BackgroundSorter> sortedNext=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<BackgroundSorter> acted=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<BackgroundSorter,Attempt> attempts=new WeakHashMap<>();
    private static final Set<BackgroundSorter> failed=Collections.newSetFromMap(new WeakHashMap<>());
    private record Attempt(LocalPlayer player,int slot,ItemSpec before,int until){}
    static boolean preferDrop(BackgroundSorter sorter){return !sortedNext.contains(sorter);}
    static void dropped(BackgroundSorter sorter,LocalPlayer player,int slot,ItemSpec before,int ticks){
        sortedNext.add(sorter);acted.add(sorter);attempts.put(sorter,new Attempt(player,slot,before,ticks+5));
    }
    static boolean consumeDrop(BackgroundSorter sorter){return acted.remove(sorter);}
    static boolean failed(BackgroundSorter sorter){return failed.contains(sorter);}
    static boolean pending(BackgroundSorter sorter,LocalPlayer player,List<ItemSpec> inventory,int ticks){
        var attempt=attempts.get(sorter);
        if(attempt==null)return false;
        if(attempt.player()!=player||!attempt.before().equals(inventory.get(attempt.slot()))){attempts.remove(sorter);return false;}
        if(ticks<attempt.until())return true;
        attempts.remove(sorter);failed.add(sorter);
        player.sendSystemMessage(Component.literal("Remembertories: auto-drop paused because the last drop was not confirmed."));
        return false;
    }
    static void sorted(BackgroundSorter sorter){sortedNext.remove(sorter);}
    static void begin(BackgroundSorter sorter){sortedNext.remove(sorter);}
    static void reset(BackgroundSorter sorter){sortedNext.remove(sorter);acted.remove(sorter);attempts.remove(sorter);failed.remove(sorter);}
}
