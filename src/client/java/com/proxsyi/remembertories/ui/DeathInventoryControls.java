package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.model.PreferenceStore;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import com.proxsyi.remembertories.sort.DeathRecovery;
import com.proxsyi.remembertories.sort.SortNowKey;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Compact death coordinates beside the inventory gear; independent of the expandable panels. */
final class DeathInventoryControls {
    private record Controls(Minecraft client,PreferenceStore store,Button button){}
    private static final Map<Screen,Controls> SCREENS=new WeakHashMap<>();
    private static final int LEFT=28, TOP=4, BUTTON_WIDTH=72;
    static void attach(Minecraft client,Screen screen,RemembertoriesClient controller,PreferenceStore store,BackgroundSorter sorter){
        var button=Button.builder(Component.literal("Sort Death"),b->{
            PreviewMode.set(controller,false);SortNowKey.requestDeathRecovery(sorter);
        }).bounds(0,TOP,BUTTON_WIDTH,20).build();
        UiTips.set(button,"Sort recovered items into their original death inventory slots.");
        Screens.getWidgets(screen).add(button);
        var controls=new Controls(client,store,button);SCREENS.put(screen,controls);
        ScreenEvents.afterTick(screen).register(s->refresh(s,controls));
        ScreenEvents.remove(screen).register(SCREENS::remove);
        refresh(screen,controls);
    }
    private static boolean show(Screen screen,Controls c){
        return DeathRecovery.pending(c.client(),c.store())&&!InventoryControls.editing(screen);
    }
    private static String[] labels(){
        var coords=DeathRecovery.coordinates();int split=coords.indexOf(" (");
        return new String[]{"Death: "+(split<0?coords:coords.substring(0,split)),split<0?"":coords.substring(split+2,coords.length()-1)};
    }
    private static int textWidth(Screen screen,Controls c){
        var l=labels();int width=Math.max(c.client().font.width(l[0]),c.client().font.width(l[1]));
        return Math.max(1,Math.min(width,screen.width-LEFT-8-(c.store().get().deathSortPriority||!DeathRecovery.hasItems(c.client(),c.store())?0:BUTTON_WIDTH+4)));
    }
    private static void refresh(Screen screen,Controls c){
        boolean visible=show(screen,c)&&DeathRecovery.hasItems(c.client(),c.store())&&!c.store().get().deathSortPriority;
        c.button().setRectangle(BUTTON_WIDTH,20,LEFT+textWidth(screen,c)+4,TOP);
        c.button().visible=visible;c.button().active=visible;
    }
    static void draw(Screen screen,GuiGraphicsExtractor g){
        var c=SCREENS.get(screen);if(c==null||!show(screen,c))return;
        int w=textWidth(screen,c);var l=labels();
        g.fill(LEFT-2,TOP,LEFT+w+2,TOP+20,0xA0101010);
        g.text(c.client().font,c.client().font.plainSubstrByWidth(l[0],w),LEFT,TOP+1,0xFFFFFFFF,true);
        g.text(c.client().font,c.client().font.plainSubstrByWidth(l[1],w),LEFT,TOP+11,0xFFD0D0D0,true);
    }
}
