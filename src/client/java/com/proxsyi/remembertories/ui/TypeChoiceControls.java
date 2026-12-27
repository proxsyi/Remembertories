package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.TypeSort;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

final class TypeChoiceControls {
    private static final Map<Screen,Button> BUTTONS=new WeakHashMap<>();
    private static final Set<Screen> TYPES=Collections.newSetFromMap(new WeakHashMap<>());
    static void attach(Screen s){
        var b=Button.builder(Component.literal("Item"),v->{if(!TYPES.add(s))TYPES.remove(s);}).bounds(0,0,80,20).build();
        UiTips.set(b,"Choose exact items or broad food, armor and weapon categories.");
        BUTTONS.put(s,b);Screens.getWidgets(s).add(b);
        ScreenEvents.remove(s).register(screen->{BUTTONS.remove(screen);TYPES.remove(screen);});
    }
    static void reset(Screen s){TYPES.remove(s);}
    static boolean type(Screen s){return TYPES.contains(s);}
    static void show(Screen s,boolean visible,int x,int y,int width,int count){
        var b=BUTTONS.get(s);if(b==null)return;
        b.setRectangle(Math.max(20,width),20,x,y);
        b.setMessage(Component.literal((type(s)?"Type":"Item")+" "+count+"/4"));
        b.visible=visible;b.active=visible;
    }
    static void setting(Screen screen,List<AbstractWidget> widgets,List<int[]> positions,BackgroundSorter sorter){
        var b=Button.builder(Component.literal("Type sorting: "+(TypeSort.enabled()?"ON":"OFF")),v->{
            TypeSort.setEnabled(!TypeSort.enabled());sorter.invalidate();
            v.setMessage(Component.literal("Type sorting: "+(TypeSort.enabled()?"ON":"OFF")));
        }).bounds(0,0,100,20).build();
        UiTips.set(b,"Allow food, armor and weapon category fallback in saved hotbar, offhand, and armor slots.");
        widgets.add(b);positions.add(new int[]{0,202,100,20});Screens.getWidgets(screen).add(b);
    }
}
