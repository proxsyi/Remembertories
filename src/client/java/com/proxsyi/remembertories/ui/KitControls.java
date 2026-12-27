package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

final class KitControls {
    static void add(Screen s,List<AbstractWidget> widgets,List<int[]> positions,PreferenceStore store,BackgroundSorter sorter,String name,int row){
        var b=Button.builder(Component.literal(label(name)),v->{
            if(!KitSelection.auto()&&name.equals(KitSelection.selectedName()))KitSelection.selectAuto();
            else KitSelection.select(name);
            sorter.reset();
            v.setMessage(Component.literal(label(name)));
            UiTips.set(v,explanation(name,store));
        }).bounds(0,0,100,20).build();
        UiTips.set(b,explanation(name,store));
        widgets.add(b);positions.add(new int[]{0,row,100,20});Screens.getWidgets(s).add(b);
    }
    private static String label(String name){
        return KitSelection.auto()?"Kit: Auto":name.equals(KitSelection.selectedName())?"Kit: Selected":"Use this kit";
    }
    private static String explanation(String name,PreferenceStore store){
        if(KitSelection.auto()){
            int selected=KitSelection.current(store);
            var layouts=store.get().layouts;
            return "Auto matches the closest kit"+(selected>=0&&selected<layouts.size()?": "+layouts.get(selected).name():"")+". Click to select "+name+" manually.";
        }
        return name.equals(KitSelection.selectedName())?"Click to return to automatic kit matching.":"Click to select this kit.";
    }
}
