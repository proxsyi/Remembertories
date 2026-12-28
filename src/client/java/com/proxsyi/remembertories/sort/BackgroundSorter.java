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
    private final Deque<Integer> actions = new ArrayDeque<>();
    private Map<Integer, ItemStack> expected = Map.of();
    private int sourceSlot = -1;
    private ItemStack expectedCarried = ItemStack.EMPTY;

    public BackgroundSorter(PreferenceStore store) { this.store = store; }
    public boolean paused() { return paused; }
    public boolean fallback() { return fallback; }
    public void invalidate() { idle = null; ManualOverrides.reset(this); DropController.reset(this); }
    public void reset() {
        cancel();
        paused = false; fallback = false; notBefore = ticks; delayUntilNanos=0; DelaySequence.reset(this); RetryGuard.reset(this); ManualOverrides.reset(this); DropController.reset(this); SortNowKey.finish(this);
    }

    public void tick(Minecraft client) {
        com.proxsyi.remembertories.ui.PresentationMode.install();
        ticks++;
        LocalPlayer player = client.player;
        if (owner != player) { reset(); owner = player; }
        var preferences = store.get();
        if(DeathRecovery.observe(client,store,cache)){idle=null;DropController.reset(this);}
        if(TypeSortUpgrade.migrate(player,preferences))idle=null;
        TypeSortUpgrade.scope(client,store);
        CombatPause.install();
        if(player!=null&&client.gui.screen()!=null&&actions.isEmpty()&&player.inventoryMenu.getCarried().isEmpty())KitSelection.selected(store,cache.read(player));
        SortNowKey.poll(this,client);
        boolean manual=SortNowKey.active(this);
        if(CombatPause.active(client,System.nanoTime())){
            boolean requested=SortNowKey.start(this);
            if(manual||!actions.isEmpty()||!expected.isEmpty())cancelForInput();
            // Continue observing manual player moves, but neither sort nor auto-drop.
            ManualOverrides.observe(this,client);
            idle=null;
            if(requested&&player!=null)player.sendSystemMessage(Component.literal("Remembertories: PvP sorting pause ("+CombatPause.secondsLeft(System.nanoTime())+"s remaining)."));
            return;
        }
        if(SortNowKey.interrupted(this)){
            cancel();SortNowKey.finish(this);notBefore=ticks+1;
            // Still observe the user's ordinary action, so manual slot protections are retained.
            ManualOverrides.observe(this,client);
            return;
        }
        if(SortNowKey.start(this)){
            cancel();DelaySequence.reset(this);DropTurn.begin(this);ManualOverrides.reset(this);manualMoved=false;
            if(player!=null&&DeathRecovery.wanted(client,store)&&DeathRecovery.preferences(client,store,manual)==null){
                player.sendSystemMessage(Component.literal("Remembertories: return to "+DeathRecovery.coordinates()+" to recover your inventory."));
                SortNowKey.finish(this);return;
            }
            if(player!=null&&DeathRecovery.preferences(client,store,manual)==null&&preferences.layouts.stream().noneMatch(InventoryPreferences.Layout::enabled)&&preferences.rules.isEmpty()){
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
        if ((!preferences.enabled&&!manual) || (DeathRecovery.wanted(client,store)&&DeathRecovery.preferences(client,store,manual)==null) || store.unavailable() || paused || player == null || client.gameMode == null ||
                player.isSpectator() || !player.isAlive()) { cancel(); SortNowKey.finish(this); return; }
        // Never operate while a container, inventory, chat, or another screen has focus.
        if ((client.gui.screen() != null && !(manual&&client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)) || player.containerMenu != player.inventoryMenu ||
                (!player.inventoryMenu.getCarried().isEmpty() && expectedCarried.isEmpty()) || player.isUsingItem()) {
            cancel(); SortNowKey.finish(this);
            return;
        }
        if (!expected.isEmpty() && !matches(player)) {
            correction(player);
            return;
        }
        if (ticks < notBefore || System.nanoTime()<delayUntilNanos || !VisibleSort.ready(this)) return;
        boolean delayed=SortPacing.delayed(preferences.mode,SortingContext.server(client),fallback);
        if (!actions.isEmpty()) {
            sendMove(client, player, delayed);
            return;
        }
        expected = Map.of();
        sourceSlot = -1; expectedCarried = ItemStack.EMPTY;
        var current = cache.read(player);
        if(DropTurn.pending(this,player,current,ticks))return;
        if (current.equals(idle)) {SortNowKey.complete(this,client);return;}
        var eligible=DropAwarePlanning.effective(this,client,store,current);
        var move = StackMergePriority.next(player,eligible,current);
        if(move.isEmpty())move=BackgroundTotemProtection.next(eligible,current,player,manual);
        if(move.isEmpty())move=StackFillPlan.next(player,eligible,current);
        boolean dropping=DropTurn.preferDrop(this)&&DropController.tick(this,client,store,current,ticks);
        if(!dropping&&move.isPresent()&&prepare(player,move.get())){
            sendMove(client,player,delayed);
            return;
        }
        // With no sort remaining, continue dropping until the saved quantity is met.
        if(dropping||DropController.tick(this,client,store,current,ticks)){
            if(DropTurn.consumeDrop(this)){
                if(manual)manualMoved=true;
                notBefore=ticks+1;
                delayUntilNanos=delayed?System.nanoTime()+DelaySequence.next(this,preferences)*1_000_000L:0;
                idle=null;
            }
            return;
        }
        if(manual){
            if(!manualMoved&&!com.proxsyi.remembertories.ui.PresentationMode.active())player.sendSystemMessage(Component.literal("Remembertories: nothing to move for this profile."));
            SortNowKey.complete(this,client);
        }
        idle=current;
        DeathRecovery.completeIfRestored(client,store,current);
    }

    private boolean prepare(LocalPlayer player, SlotPlanner.Swap swap) {
        var current=cache.read(player);
        var eligible=DropAwarePlanning.effective(this,Minecraft.getInstance(),store,current);
        var path=StackFillPlan.path(player,eligible,current,swap);
        if(path.isEmpty())path=DirectMoveChain.plan(player,eligible,current,swap,SortNowKey.active(this));
        if(path.size()<2)return false;
        sourceSlot=path.getFirst();actions.addAll(path);
        expected=new HashMap<>();
        for(int action:path){int slot=StackClick.slot(action);expected.putIfAbsent(slot,InventoryView.stack(player,slot).copy());}
        expectedCarried=ItemStack.EMPTY;
        RetryGuard.begin(this,expected);
        return true;
    }

    private void sendMove(Minecraft client, LocalPlayer player, boolean delayed) {
        // Keep hidden moves atomic: never leave a stack on an invisible cursor
        // between ticks. Configured delay separates complete logical moves.
        if(VisibleSort.active(this)){sendOne(client,player,delayed);return;}
        while(!actions.isEmpty()&&!paused){
            sendOne(client,player,false);
            if(!matches(player))break;
        }
        if(delayed)delayUntilNanos=System.nanoTime()+DelaySequence.next(this,store.get())*1_000_000L;
    }

    private void sendOne(Minecraft client, LocalPlayer player, boolean delayed) {
        if(!matches(player)){correction(player);return;}
        int action=actions.peek();
        int index=StackClick.slot(action);
        Slot slot=InventoryView.slot(player,index);
        if(slot==null||!slot.mayPickup(player)){
            cancel();paused=true;SortNowKey.finish(this);return;
        }
        ItemStack previous=slot.getItem().copy(), carried=expectedCarried.copy();
        var outcome=StackClick.predict(slot,previous,carried,action<0);
        if(outcome==null){
            cancel();paused=true;SortNowKey.finish(this);return;
        }
        boolean visible=VisibleSort.active(this);
        if(visible&&!VisibleSort.pointed(this,slot)){
            if(!VisibleSort.point(this,client,slot)){cancel();SortNowKey.finish(this);}
            else notBefore=ticks+1;
            return;
        }
        actions.remove();
        RetryGuard.step(this,expected,expectedCarried);
        expected.put(index,outcome.slot());expectedCarried=outcome.cursor();
        client.gameMode.handleContainerInput(player.inventoryMenu.containerId,slot.index,action<0?1:0,ContainerInput.PICKUP,player);
        if(SortNowKey.active(this))manualMoved=true;
        if(visible)VisibleSort.clicked(this,slot);
        ManualOverrides.ownAction(this,player);
        if(!matches(player)){correction(player);return;}
        if(actions.isEmpty())DropTurn.sorted(this);
        notBefore=ticks+1;
        delayUntilNanos=delayed?System.nanoTime()+DelaySequence.next(this,store.get())*1_000_000L:0;
        idle=null;
    }

    private boolean matches(LocalPlayer player) {
        for(var entry:expected.entrySet())
            if(!ItemStack.matches(InventoryView.stack(player,entry.getKey()),entry.getValue()))return false;
        return ItemStack.matches(player.inventoryMenu.getCarried(),expectedCarried);
    }

    /** Stop before ordinary player input; return only a stack we demonstrably picked up. */
    void cancelForInput(){
        cancel();SortNowKey.finish(this);
    }

    private void cancel() {
        var client=Minecraft.getInstance();
        var player=client.player;
        boolean held=player!=null&&player==owner&&sourceSlot>=0&&!player.inventoryMenu.getCarried().isEmpty();
        if(held&&client.gameMode!=null&&player.containerMenu==player.inventoryMenu&&
                !expectedCarried.isEmpty()&&matches(player)){
            var source=InventoryView.slot(player,sourceSlot);
            if(source!=null&&source.getItem().isEmpty()&&source.mayPlace(expectedCarried)&&
                    expectedCarried.getCount()<=source.getMaxStackSize(expectedCarried)){
                client.gameMode.handleContainerInput(player.inventoryMenu.containerId,source.index,0,ContainerInput.PICKUP,player);
                ManualOverrides.ownAction(this,player);
            }
        }
        if(held&&!player.inventoryMenu.getCarried().isEmpty()&&player.isAlive()){
            // A concurrent or server-side correction may invalidate our exact snapshot.
            // Never guess where a carried stack belongs or throw it onto the ground.
            if(client.gui.screen()==null&&player.containerMenu==player.inventoryMenu)
                client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player));
            player.sendSystemMessage(Component.literal("Remembertories: sorting interrupted. Place the carried item in your inventory."));
        }
        actions.clear();expected=Map.of();sourceSlot=-1;expectedCarried=ItemStack.EMPTY;idle=null;delayUntilNanos=0;
    }

    private void correction(LocalPlayer player) {
        boolean rejected = RetryGuard.rollback(this, player);
        if(rejected&&RetryGuard.stepRestored(this,player)){
            expected=RetryGuard.previousSlots(this);
            expectedCarried=RetryGuard.previousCarried(this);
        }
        cancel(); SortNowKey.finish(this);
        // Pickups, consumption, death and independent changes are not rejected clicks.
        if (!rejected) { notBefore = ticks + 2; return; }
        idle = cache.read(player);
        notBefore = ticks + 5;
        if (!RetryGuard.repeated(this, ticks)) return;
        if (store.get().mode == InventoryPreferences.Mode.AUTO && !fallback && !SortingContext.server(Minecraft.getInstance())) {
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
