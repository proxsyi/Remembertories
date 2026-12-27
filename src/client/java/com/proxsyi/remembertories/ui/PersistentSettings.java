package com.proxsyi.remembertories.ui;

import net.minecraft.client.gui.screens.Screen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import java.util.*;

final class PersistentSettings {
    private static final Map<Screen,InventoryExtras> PANELS=new WeakHashMap<>();
    static void attach(Screen screen,InventoryExtras panel){
        PANELS.put(screen,panel);
        ScreenEvents.remove(screen).register(PANELS::remove);
    }
    static InventoryExtras get(Screen screen){return PANELS.get(screen);}
}
