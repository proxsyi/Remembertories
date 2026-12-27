package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.InventoryPreferences;
import com.proxsyi.remembertories.sort.InventoryView;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** A preview is visual only. A click on a displayed slot exits preview without moving a real item. */
public final class PreviewInput {
    public static void attach(Screen screen,RemembertoriesClient controller){
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->{
            if(!PreviewMode.active(controller))return true;
            var player=Minecraft.getInstance().player;if(player==null)return true;
            var geo=(ContainerScreenAccessor)s;int left=geo.remembertoriesLeft(),top=geo.remembertoriesTop();
            for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
                var slot=InventoryView.slot(player,i);
                if(slot!=null&&event.x()>=left+slot.x&&event.x()<left+slot.x+16&&event.y()>=top+slot.y&&event.y()<top+slot.y+16){
                    PreviewMode.set(controller,false);PreviewInputRelease.mark(s);return false;
                }
            }
            return true;
        });
        ScreenMouseEvents.allowMouseRelease(screen).register(PreviewInputRelease::allow);
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,event)->{
            if(!PreviewMode.active(controller))return true;
            var o=Minecraft.getInstance().options;
            boolean changes=o.keySwapOffhand.matches(event)||o.keyDrop.matches(event);
            for(var key:o.keyHotbarSlots)changes|=key.matches(event);
            if(changes){PreviewMode.set(controller,false);return false;}
            return true;
        });
    }
}
