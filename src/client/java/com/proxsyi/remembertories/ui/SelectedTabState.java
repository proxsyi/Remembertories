package com.proxsyi.remembertories.ui;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
final class SelectedTabState {
    private static final Map<Screen,Integer> SELECTED=new WeakHashMap<>();
    static void set(Screen s,int tab){SELECTED.put(s,tab);}
    static int get(Screen s){return SELECTED.getOrDefault(s,0);}
}
