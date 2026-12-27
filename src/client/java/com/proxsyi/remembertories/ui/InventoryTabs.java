package com.proxsyi.remembertories.ui;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

final class InventoryTabs {
    static void add(Screen screen,List<AbstractWidget> widgets,List<int[]> positions,int current,Runnable cycle){
        if(screen.width>0)return;
        var geometry=(com.proxsyi.remembertories.mixin.ContainerScreenAccessor)screen;
        int space=screen.width-geometry.remembertoriesLeft()-geometry.remembertoriesWidth()-28;
        String[] labels=space<138?new String[]{"Set.","Saves","Rules"}:new String[]{"Settings","Saves","Rules"};
        String[] descriptions={"Sorting, scope and auto-drop settings.","Saved inventory layouts and priority.","Preferred item rules and conditions."};
        int[] pages={2,0,1};
        for(int i=0;i<3;i++){
            int target=pages[i], steps=Math.floorMod(target-current,3);
            var b=Button.builder(Component.literal(labels[i]),v->{for(int j=0;j<steps;j++)cycle.run();})
                .bounds(0,0,20,20).build();
            b.active=steps!=0;UiTips.set(b,descriptions[i]);
            widgets.add(b);positions.add(new int[]{i,-100,1,20});
            Screens.getWidgets(screen).add(b);
        }
    }
}
