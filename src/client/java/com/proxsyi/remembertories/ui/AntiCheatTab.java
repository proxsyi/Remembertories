package com.proxsyi.remembertories.ui;
import java.util.*;
import net.minecraft.client.gui.screens.Screen;
/** Separately retained tab state avoids disrupting the running settings screen during hot reload. */
final class AntiCheatTab implements Runnable{
    private static final Set<Screen> OPEN=Collections.newSetFromMap(new WeakHashMap<>());
    private final Screen screen;
    AntiCheatTab(Screen screen){this.screen=screen;}
    static boolean active(Screen screen){return OPEN.contains(screen);}
    static void clear(Screen screen){OPEN.remove(screen);}
    @Override public void run(){OPEN.add(screen);screen.resize(screen.width,screen.height);}
}
