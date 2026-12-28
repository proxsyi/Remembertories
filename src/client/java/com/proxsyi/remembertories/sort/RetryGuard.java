package com.proxsyi.remembertories.sort;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

final class RetryGuard {
    private static final Map<BackgroundSorter, State> STATES = new WeakHashMap<>();
    private static final class State {
        Map<Integer, ItemStack> before = Map.of(), step = Map.of();
        ItemStack stepCarried=ItemStack.EMPTY;
        int rejections, last;
    }
    private static State state(BackgroundSorter sorter) {
        return STATES.computeIfAbsent(sorter, s -> new State());
    }
    static void reset(BackgroundSorter sorter) { STATES.remove(sorter); }
    static boolean first(BackgroundSorter sorter) { return !STATES.containsKey(sorter); }
    static void begin(BackgroundSorter sorter, Map<Integer, ItemStack> before) {
        var s = state(sorter); s.before = Map.copyOf(before); s.step = Map.of(); s.stepCarried=ItemStack.EMPTY;
    }
    static void step(BackgroundSorter sorter, Map<Integer,ItemStack> before, ItemStack carried) {
        var s=state(sorter); s.step=Map.copyOf(before);s.stepCarried=carried.copy();
    }
    static boolean rollback(BackgroundSorter sorter, LocalPlayer player) {
        var s = state(sorter);
        return restored(player, s.step,s.stepCarried) || restored(player, s.before,ItemStack.EMPTY);
    }
    static boolean stepRestored(BackgroundSorter sorter,LocalPlayer player){
        var s=state(sorter);return restored(player,s.step,s.stepCarried);
    }
    static Map<Integer,ItemStack> previousSlots(BackgroundSorter sorter){return state(sorter).step;}
    static ItemStack previousCarried(BackgroundSorter sorter){return state(sorter).stepCarried;}
    private static boolean restored(LocalPlayer p, Map<Integer, ItemStack> snapshot,ItemStack carried) {
        if(snapshot.isEmpty()) return false;
        for(var e:snapshot.entrySet())
            if(!ItemStack.matches(InventoryView.stack(p,e.getKey()),e.getValue())) return false;
        return ItemStack.matches(p.inventoryMenu.getCarried(),carried);
    }
    static boolean repeated(BackgroundSorter sorter, int tick) {
        var s = state(sorter);
        if(tick - s.last > 200) s.rejections = 0;
        s.last=tick;
        return ++s.rejections >= 3;
    }
}
