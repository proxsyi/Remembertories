package com.proxsyi.remembertories.ui;

import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Vector2i;

/** Fit only Remembertories tooltips, preserving vanilla item and other-mod tooltips. */
public final class ScreenFittingTooltip {
    private static final Map<AbstractWidget,Component> TEXT=new WeakHashMap<>();
    private static final Map<Screen,Object> HOOKS=new WeakHashMap<>();
    private static final Map<AbstractWidget,Layout> LAYOUTS=new WeakHashMap<>();
    private record Layout(int width,int height,List<FormattedCharSequence> lines){}
    private static final ClientTooltipPositioner CLAMP=(sw,sh,mx,my,w,h)->{
        int x=mx+12;
        if(x+w+8>sw)x=mx-w-12;
        int y=my-12;
        if(y+h+8>sh)y=sh-h-8;
        return new Vector2i(Math.clamp(x,8,Math.max(8,sw-w-8)),Math.clamp(y,8,Math.max(8,sh-h-8)));
    };
    private ScreenFittingTooltip(){}
    public static void set(AbstractWidget widget,Component help){
        TEXT.put(widget,help);LAYOUTS.remove(widget);
        widget.setTooltip(Tooltip.create(help));
        widget.setTooltipDelay(java.time.Duration.ZERO);
        var screen=Minecraft.getInstance().gui.screen();
        if(screen==null)return;
        var event=ScreenEvents.afterForeground(screen);
        if(HOOKS.get(screen)!=event){
            HOOKS.put(screen,event);
            event.register((s,g,x,y,d)->render(s,g,x,y));
        }
    }
    private static void render(Screen screen,GuiGraphicsExtractor g,int x,int y){
        var client=Minecraft.getInstance();
        AbstractWidget chosen=null;
        for(var child:screen.children()){
            if(child instanceof AbstractWidget w&&w.visible&&TEXT.containsKey(w)){
                if(x>=w.getX()&&x<w.getX()+w.getWidth()&&y>=w.getY()&&y<w.getY()+w.getHeight()){chosen=w;break;}
                if(w.isFocused()&&client.getLastInputType().isKeyboard())chosen=w;
            }
        }
        if(chosen==null)return;
        int width=g.guiWidth(),height=g.guiHeight();
        var layout=LAYOUTS.get(chosen);
        if(layout==null||layout.width()!=width||layout.height()!=height){
            int max=Math.max(1,width-20);
            int wrap=Math.min(170,max);
            var lines=client.font.split(TEXT.get(chosen),wrap);
            // Prefer ordinary Minecraft wrapping; expand the width if vertical room is tight.
            if(lines.size()*12+20>height&&wrap<max)lines=client.font.split(TEXT.get(chosen),max);
            layout=new Layout(width,height,lines);LAYOUTS.put(chosen,layout);
        }
        if(!layout.lines().isEmpty())g.setTooltipForNextFrame(client.font,List.of(),Optional.of(new FlatTooltipText(layout.lines())),CLAMP,x,y,true,null);
    }
}
