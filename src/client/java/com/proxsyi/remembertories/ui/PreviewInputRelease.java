package com.proxsyi.remembertories.ui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.*;
final class PreviewInputRelease {
    private static final Set<Screen> CONSUMED=Collections.newSetFromMap(new WeakHashMap<>());
    static void mark(Screen s){CONSUMED.add(s);}
    static boolean allow(Screen s,MouseButtonEvent event){return !CONSUMED.remove(s);}
}
