package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.InventoryPreferences;
import com.proxsyi.remembertories.sort.InventoryView;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Route preview input to the saved-layout editor, not the live inventory. */
public final class PreviewInput {
    public static void attach(Screen screen,RemembertoriesClient controller){
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->{
            return PreviewEditor.click(s,controller,event);
        });
        ScreenMouseEvents.allowMouseRelease(screen).register(PreviewInputRelease::allow);
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,event)->{
            if(!PreviewMode.active(controller))return true;
            var o=Minecraft.getInstance().options;
            boolean changes=o.keySwapOffhand.matches(event)||o.keyDrop.matches(event);
            for(var key:o.keyHotbarSlots)changes|=key.matches(event);
            if(changes)return false;
            return true;
        });
    }
}
