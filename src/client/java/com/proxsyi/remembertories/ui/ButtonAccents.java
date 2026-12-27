package com.proxsyi.remembertories.ui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/** Accents only: the vanilla button sprite, label, and hover state remain untouched. */
final class ButtonAccents {
    private ButtonAccents(){}
    static void attach(Screen screen,Button prefer,Button lock){
        ScreenEvents.afterForeground(screen).register((s,g,mx,my,d)->{
            draw(g,prefer,0xFFFFC74D,0xFF99651B);
            draw(g,lock,0xFFFF5555,0xFF8B2323);
        });
    }
    private static void draw(GuiGraphicsExtractor g,Button b,int light,int shadow){
        if(!b.visible)return;
        int x=b.getX()+1,y=b.getY()+1,w=b.getWidth()-2,h=b.getHeight()-2;
        if(w<4||h<4)return;
        g.fill(x,y,x+w,y+1,light);
        g.fill(x,y,x+1,y+h,light);
        g.fill(x,y+h-1,x+w,y+h,shadow);
        g.fill(x+w-1,y,x+w,y+h,shadow);
        g.fill(x+1,y+1,x+4,y+2,light);
        g.fill(x+1,y+1,x+2,y+4,light);
        g.fill(x+w-4,y+h-2,x+w-1,y+h-1,shadow);
        g.fill(x+w-2,y+h-4,x+w-1,y+h-1,shadow);
    }
}
