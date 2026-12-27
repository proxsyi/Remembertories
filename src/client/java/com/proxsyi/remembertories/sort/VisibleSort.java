package com.proxsyi.remembertories.sort;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/** Ordinary inventory UI ownership only; no fabricated input or packet bypass. */
final class VisibleSort {
    private record Run(LocalPlayer owner, InventoryScreen screen, boolean opened){}
    private static final Map<BackgroundSorter, Run> RUNS=new WeakHashMap<>();
    static boolean begin(BackgroundSorter sorter,Minecraft client,boolean requestedVisible){
        if(!requestedVisible)return true;
        var player=client.player;
        if(player==null||client.gameMode==null||!player.isAlive()||player.isSpectator()||player.hasInfiniteMaterials()||
                player.containerMenu!=player.inventoryMenu||!player.inventoryMenu.getCarried().isEmpty()||
                player.isUsingItem())return false;
        var current=client.gui.screen();
        if(current instanceof InventoryScreen inventory){
            RUNS.put(sorter,new Run(player,inventory,false));
            return true;
        }
        if(current!=null)return false;
        var inventory=new InventoryScreen(player);
        RUNS.put(sorter,new Run(player,inventory,true));
        client.gui.setScreen(inventory);
        return client.gui.screen()==inventory;
    }
    static boolean active(BackgroundSorter sorter){return RUNS.containsKey(sorter);}
    static boolean valid(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.get(sorter);
        return run==null||run.owner()==client.player&&run.screen()==client.gui.screen()&&run.owner().isAlive();
    }
    static void cancel(BackgroundSorter sorter){RUNS.remove(sorter);}
    static void complete(BackgroundSorter sorter,Minecraft client){
        var run=RUNS.remove(sorter);
        if(run!=null&&run.opened()&&run.owner()==client.player&&run.screen()==client.gui.screen()&&run.owner().isAlive())
            run.screen().onClose();
    }
}
