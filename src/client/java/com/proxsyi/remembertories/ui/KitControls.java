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
        return KitSelection.auto()?"Kit Selection: Auto":name.equals(KitSelection.selectedName())?"Kit Selection: Selected":"Kit Selection: Use This Kit";
    }
    private static String explanation(String name,PreferenceStore store){
        return "Auto: Matches your items to use your closest saved inventory.\nSelected: Uses the manually selected kit.\n? "+
            (!KitSelection.auto()&&name.equals(KitSelection.selectedName())?"Click to return to Auto.":"Click to use your selected kit.");
    }
}
