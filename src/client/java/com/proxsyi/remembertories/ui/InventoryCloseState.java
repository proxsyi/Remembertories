package com.proxsyi.remembertories.ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
final class InventoryCloseState {
    private static boolean closed;
    static void attach(Screen screen){ScreenEvents.remove(screen).register(s->closed=true);}
    static boolean consume(){boolean value=closed;closed=false;return value;}
}
