package com.proxsyi.remembertories.sort;

import com.proxsyi.remembertories.model.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BackgroundSorter {
    private final PreferenceStore store;
    private LocalPlayer owner;
    private List<ItemSpec> idle;
    private final InventoryView.SnapshotCache cache = new InventoryView.SnapshotCache();
    private boolean fallback;
    private boolean paused;
    private int ticks;
    private int notBefore;
    private final Deque<Click> actions = new ArrayDeque<>();
    private Map<Integer, ItemStack> expected = Map.of();
    private int scratch = -1;
    private record Click(int inventorySlot, int hotbar) {}

    public BackgroundSorter(PreferenceStore store) { this.store = store; }
    public boolean paused() { return paused; }
    public boolean fallback() { return fallback; }
    public void invalidate() { idle = null; }
    public void reset() {
        actions.clear(); expected = Map.of(); scratch = -1; idle = null;
        paused = false; fallback = false; notBefore = ticks;
    }

    public void tick(Minecraft client) {
        ticks++;
        LocalPlayer player = client.player;
        if (owner != player) { owner = player; reset(); }
        var preferences = store.get();
        if (!preferences.enabled || paused || player == null || client.gameMode == null ||
                player.isSpectator() || !player.isAlive()) { cancel(); return; }
        // Never operate while a container, inventory, chat, or another screen has focus.
        if (client.gui.screen() != null || player.containerMenu != player.inventoryMenu ||
                !player.inventoryMenu.getCarried().isEmpty() || player.isUsingItem() ||
                (scratch >= 0 && player.getInventory().getSelectedSlot() == scratch)) {
            cancel();
            return;
        }
        if (!expected.isEmpty() && !matches(player, expected)) {
            correction(player);
            return;
        }
        if (ticks < notBefore) return;
        boolean delayed = preferences.mode == InventoryPreferences.Mode.DELAYED ||
                (preferences.mode == InventoryPreferences.Mode.AUTO && fallback);
        if (!actions.isEmpty()) {
            sendOne(client, player, delayed);
            return;
        }
        expected = Map.of();
        scratch = -1;
        var current = cache.read(player);
        if (current.equals(idle)) return;
        var move = SlotPlanner.next(preferences, current);
        if (move.isEmpty()) { idle = current; return; }
        if (!prepare(player, move.get())) { idle = current; return; }
        // Instant completes one logical swap as a bounded batch; delay spaces vanilla clicks.
        if (delayed) sendOne(client, player, true);
        else {
            while (!actions.isEmpty() && !paused) {
                sendOne(client, player, false);
                if (actions.isEmpty() || !matches(player, expected)) break;
            }
        }
    }

    private boolean prepare(LocalPlayer player, SlotPlanner.Swap swap) {
        int source = swap.source(), target = swap.target();
        var first = InventoryView.slot(player, source);
        var second = InventoryView.slot(player, target);
        if (first == null || second == null || !first.mayPickup(player) || !second.mayPickup(player)
                || !first.mayPlace(second.getItem()) && !second.getItem().isEmpty()
                || !second.mayPlace(first.getItem())) return false;
        if (source < 9 || target < 9 || source == InventoryPreferences.OFFHAND || target == InventoryPreferences.OFFHAND) {
            int hotbar = source == InventoryPreferences.OFFHAND || source < 9 ? source : target;
            actions.add(new Click(source == hotbar ? target : source, hotbar));
        } else {
            int selected = player.getInventory().getSelectedSlot();
            var locked = store.get().lockedSlots;
            // An ordinary hotbar swap can exchange any two main slots in three clicks.
            // No cursor, drops, creative item injection or simultaneous container access.
            for (int i = 0; i < 9; i++) {
                if (i == selected || locked.contains(i)) continue;
                Slot slot = InventoryView.slot(player, i);
                if (slot != null && slot.mayPickup(player) && slot.mayPlace(first.getItem())
                        && (second.getItem().isEmpty() || slot.mayPlace(second.getItem()))
                        && (slot.getItem().isEmpty() || first.mayPlace(slot.getItem()))) {
                    if (scratch < 0 || slot.getItem().isEmpty()) scratch = i;
                    if (slot.getItem().isEmpty()) break;
                }
            }
            if (scratch < 0) return false;
            actions.add(new Click(source, scratch));
            actions.add(new Click(target, scratch));
            actions.add(new Click(source, scratch));
        }
        var map = new HashMap<Integer, ItemStack>();
        map.put(source, InventoryView.stack(player,source).copy());
        map.put(target, InventoryView.stack(player,target).copy());
        if (scratch >= 0) map.put(scratch, InventoryView.stack(player,scratch).copy());
        expected = map;
        return true;
    }

    private void sendOne(Minecraft client, LocalPlayer player, boolean delayed) {
        if (!matches(player, expected)) { correction(player); return; }
        Click action = actions.remove();
        Slot slot = InventoryView.slot(player, action.inventorySlot());
        Slot hotbar = InventoryView.slot(player, action.hotbar());
        if (slot == null || hotbar == null || !slot.mayPickup(player) || !hotbar.mayPickup(player)) {
            cancel(); paused = true; return;
        }
        ItemStack first = InventoryView.stack(player,action.inventorySlot()).copy();
        ItemStack second = InventoryView.stack(player,action.hotbar()).copy();
        if ((!second.isEmpty() && !slot.mayPlace(second)) || (!first.isEmpty() && !hotbar.mayPlace(first))
                || first.getCount() > hotbar.getMaxStackSize(first) || second.getCount() > slot.getMaxStackSize(second)) {
            cancel(); paused = true; return;
        }
        expected.put(action.inventorySlot(), second);
        expected.put(action.hotbar(), first);
        // Supported client game-mode action: server remains authoritative over the real menu.
        client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot.index,
                InventoryView.actualIndex(action.hotbar()), ContainerInput.SWAP, player);
        if (!matches(player, expected)) { correction(player); return; }
        notBefore = ticks + (delayed ? store.get().delayTicks : 2);
        idle = null;
    }

    private static boolean matches(LocalPlayer player, Map<Integer, ItemStack> predicted) {
        for (var entry : predicted.entrySet())
            if (!ItemStack.matches(InventoryView.stack(player,entry.getKey()), entry.getValue())) return false;
        return player.inventoryMenu.getCarried().isEmpty();
    }

    private void cancel() {
        actions.clear(); expected = Map.of(); scratch = -1; idle = null;
    }

    private void correction(LocalPlayer player) {
        cancel();
        // A corrected prediction can be ordinary synchronization delay. Do not
        // retry the rejected move immediately; wait for new inventory input.
        idle = cache.read(player);
        if (store.get().mode == InventoryPreferences.Mode.AUTO && !fallback) {
            fallback = true;
            notBefore = ticks + 20;
            player.sendSystemMessage(Component.literal("Remembertories: inventory changed during a move. Using delayed mode on the next inventory change."));
        } else {
            paused = true;
            player.sendSystemMessage(Component.literal("Remembertories: inventory action was not confirmed. Sorting paused; resume only where the server permits it."));
        }
    }
}
