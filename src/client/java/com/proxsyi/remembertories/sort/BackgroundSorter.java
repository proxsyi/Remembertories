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
    private boolean manualMoved;
    private int ticks;
    private int notBefore;
    private long delayUntilNanos;
    private final Deque<Click> actions = new ArrayDeque<>();
    private Map<Integer, ItemStack> expected = Map.of();
    private int scratch = -1;
    private record Click(int inventorySlot, int hotbar) {}

    public BackgroundSorter(PreferenceStore store) { this.store = store; }
    public boolean paused() { return paused; }
    public boolean fallback() { return fallback; }
    public void invalidate() { idle = null; ManualOverrides.reset(this); DropController.reset(this); }
    public void reset() {
        actions.clear(); expected = Map.of(); scratch = -1; idle = null;
        paused = false; fallback = false; notBefore = ticks; delayUntilNanos=0; DelaySequence.reset(this); RetryGuard.reset(this); ManualOverrides.reset(this); DropController.reset(this); SortNowKey.finish(this);
    }

    public void tick(Minecraft client) {
        ticks++;
        LocalPlayer player = client.player;
        if (owner != player) { owner = player; reset(); }
        var preferences = store.get();
        if(TypeSortUpgrade.migrate(player,preferences))idle=null;
        TypeSortUpgrade.scope(client,store);
        if(player!=null&&client.gui.screen()!=null)KitSelection.selected(store,cache.read(player));
        SortNowKey.poll(this,client);
        boolean manual=SortNowKey.active(this);
        if(SortNowKey.interrupted(this)){
            cancel();SortNowKey.finish(this);notBefore=ticks+1;
            // Still observe the user's ordinary action, so manual slot protections are retained.
            ManualOverrides.observe(this,client);
            return;
        }
        if(SortNowKey.start(this)){
            cancel();DelaySequence.reset(this);manualMoved=false;
            if(player!=null&&preferences.layouts.stream().noneMatch(InventoryPreferences.Layout::enabled)&&preferences.rules.isEmpty()){
                player.sendSystemMessage(Component.literal("Remembertories: no enabled saves in "+store.scopeLabel()+". Save a profile or switch scope."));
                SortNowKey.finish(this);return;
            }
            if(!VisibleSort.begin(this,client,preferences.visibleSort)){
                if(player!=null)player.sendSystemMessage(Component.literal("Remembertories: finish your current action before sorting."));
                SortNowKey.finish(this);return;
            }
        }
        if(!VisibleSort.valid(this,client)||!VisibleSort.pointerStillOwned(this,client)){cancel();SortNowKey.finish(this);return;}
        if (ManualOverrides.observe(this,client)) { cancel(); SortNowKey.finish(this); notBefore=ticks+1; return; }
        if (RetryGuard.first(this) && actions.isEmpty() && expected.isEmpty()) {
            fallback = false; paused = false; RetryGuard.begin(this, Map.of());
        }
        if ((!preferences.enabled&&!manual) || store.unavailable() || paused || player == null || client.gameMode == null ||
                player.isSpectator() || !player.isAlive()) { cancel(); SortNowKey.finish(this); return; }
        // Never operate while a container, inventory, chat, or another screen has focus.
        if ((client.gui.screen() != null && !(manual&&client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)) || player.containerMenu != player.inventoryMenu ||
                !player.inventoryMenu.getCarried().isEmpty() || player.isUsingItem() ||
                (scratch >= 0 && player.getInventory().getSelectedSlot() == scratch)) {
            cancel(); SortNowKey.finish(this);
            return;
        }
        if (!expected.isEmpty() && !matches(player, expected)) {
            correction(player);
            return;
        }
        if (ticks < notBefore || System.nanoTime()<delayUntilNanos || !VisibleSort.ready(this)) return;
        boolean delayed = VisibleSort.active(this) || preferences.mode == InventoryPreferences.Mode.DELAYED ||
                (preferences.mode == InventoryPreferences.Mode.AUTO && fallback);
        if (!actions.isEmpty()) {
            sendOne(client, player, delayed);
            return;
        }
        expected = Map.of();
        scratch = -1;
        var current = cache.read(player);
        if (current.equals(idle)) {SortNowKey.complete(this,client);return;}
        var move = SlotPlanner.next(ManualOverrides.effective(this,preferences), current);
        if (move.isEmpty()) { if(manual){if(!manualMoved)player.sendSystemMessage(Component.literal("Remembertories: nothing to move for this profile."));SortNowKey.complete(this,client);idle=current;} else if(!DropController.tick(this,client,store,current,ticks))idle = current; return; }
        if (!prepare(player, move.get())) { idle = current; SortNowKey.finish(this); return; }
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
            var locked = ManualOverrides.protectedSlots(this,store.get());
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
        RetryGuard.begin(this, map);
        return true;
    }

    private void sendOne(Minecraft client, LocalPlayer player, boolean delayed) {
        if (!matches(player, expected)) { correction(player); return; }
        Click action = actions.peek();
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
        // Visible mode moves the actual in-game cursor, then waits a tick before
        // using a normal SWAP. A swap never picks up a stack or throws one.
        boolean visible=VisibleSort.active(this);
        if(visible&&!VisibleSort.pointed(this,slot)){
            if(!VisibleSort.point(this,client,slot)){cancel();SortNowKey.finish(this);}
            else notBefore=ticks+1;
            return;
        }
        actions.remove();
        RetryGuard.step(this, action.inventorySlot(), action.hotbar(), first, second);
        expected.put(action.inventorySlot(), second);
        expected.put(action.hotbar(), first);
        // Supported client game-mode action: server remains authoritative over the real menu.
        client.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot.index,
                InventoryView.actualIndex(action.hotbar()), ContainerInput.SWAP, player);
        if(SortNowKey.active(this))manualMoved=true;
        if(visible)VisibleSort.clicked(this,slot);
        ManualOverrides.ownAction(this,player);
        if (!matches(player, expected)) { correction(player); return; }
        if(visible&&!VisibleSort.point(this,client,hotbar)){cancel();SortNowKey.finish(this);return;}
        notBefore=ticks+1;
        delayUntilNanos=delayed?System.nanoTime()+DelaySequence.next(this,store.get())*1_000_000L:0;
        idle = null;
    }

    private static boolean matches(LocalPlayer player, Map<Integer, ItemStack> predicted) {
        for (var entry : predicted.entrySet())
            if (!ItemStack.matches(InventoryView.stack(player,entry.getKey()), entry.getValue())) return false;
        return player.inventoryMenu.getCarried().isEmpty();
    }

    private void cancel() {
        actions.clear(); expected = Map.of(); scratch = -1; idle = null; delayUntilNanos=0;
    }

    private void correction(LocalPlayer player) {
        boolean rejected = RetryGuard.rollback(this, player);
        cancel(); SortNowKey.finish(this);
        // Pickups, consumption, death and independent changes are not rejected clicks.
        if (!rejected) { notBefore = ticks + 2; return; }
        idle = cache.read(player);
        notBefore = ticks + 5;
        if (!RetryGuard.repeated(this, ticks)) return;
        if (store.get().mode == InventoryPreferences.Mode.AUTO && !fallback) {
            fallback = true;
            notBefore = ticks + 20;
            RetryGuard.reset(this);
            RetryGuard.begin(this, Map.of());
            player.sendSystemMessage(Component.literal("Remembertories: repeated rejected moves. Delayed mode will be used on the next inventory change."));
        } else {
            paused = true;
            player.sendSystemMessage(Component.literal("Remembertories: repeated rejected moves. Sorting paused."));
        }
    }
}
