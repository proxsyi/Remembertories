package com.proxsyi.remembertories.compat;

import com.proxsyi.remembertories.ui.ModMenuRequest;
import com.terraformersmc.modmenu.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public final class RemembertoriesModMenu implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory(){
        return parent->{
            var client=Minecraft.getInstance();
            if(client.player!=null&&client.level!=null){
                ModMenuRequest.open();
                return new InventoryScreen(client.player);
            }
            return new InventoryNotice(parent);
        };
    }
    private static final class InventoryNotice extends Screen {
        private final Screen parent;
        InventoryNotice(Screen parent){super(Component.literal("Remembertories"));this.parent=parent;}
        @Override protected void init(){
            addRenderableWidget(Button.builder(Component.literal("Back"),b->onClose())
                .bounds(width/2-50,height/2+25,100,20).build());
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta){
            super.extractRenderState(g,mouseX,mouseY,delta);
            g.centeredText(font,title,width/2,height/2-24,0xFFFFFFFF);
            g.centeredText(font,"Join a world to configure Remembertories.",width/2,height/2-6,0xFFE0E0E0);
            g.centeredText(font,"Open your inventory and select the settings gear.",width/2,height/2+6,0xFFE0E0E0);
        }
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
}
