package com.proxsyi.remembertories.ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
public final class InventoryRendering {
    private InventoryRendering() {}
    public static void attach(Screen screen){
        ScreenEvents.afterBackground(screen).register((s,g,x,y,d)->InventoryControls.draw(s,g));
    }
}
