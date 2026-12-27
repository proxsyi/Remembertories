package com.proxsyi.remembertories.ui;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
final class InventoryTabClose {
    private static final Map<Screen,Runnable> CLOSE=new WeakHashMap<>();
    static void set(Screen screen,Runnable action){if(!CLOSE.containsKey(screen))net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(screen).register(CLOSE::remove);CLOSE.put(screen,action);}
    static boolean close(Screen screen){var action=CLOSE.remove(screen);if(action==null)return false;action.run();return true;}
}
