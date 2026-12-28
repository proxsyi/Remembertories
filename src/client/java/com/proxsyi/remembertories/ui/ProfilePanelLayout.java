package com.proxsyi.remembertories.ui;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/** Two balanced panels: browse/choose profiles on the left; edit and act on the right. */
final class ProfilePanelLayout {
    private record Panel(int x,int y,int width,int gap,int buttonHeight){}
    private record Label(String full,String visible){}
    private static final Map<AbstractWidget,Label> LABELS=new WeakHashMap<>();
    static String originalLabel(AbstractWidget b){
        String text=b.getMessage().getString();var previous=LABELS.get(b);
        return previous!=null&&text.equals(previous.visible())?previous.full():text;
    }
    private static void fit(AbstractWidget b,int width){
        if(!(b instanceof Button))return;
        var font=Minecraft.getInstance().font;
        String full=originalLabel(b),text=full;int available=Math.max(1,width-8);
        if(font.width(text)>available){
            String compact=full.replace("Convert to Local profile","Convert to Local").replace("Convert to Global profile","Convert to Global").replace("Profile Auto-Drop: ","Auto-Drop: ").replace("Kit Selection: ","Kit: ");
            if(font.width(compact)>available)compact=compact.replace("Convert to ","To ").replace("Auto-Drop: ","Drop: ");
            if(font.width(compact)>available)compact=font.plainSubstrByWidth(compact,Math.max(0,available-font.width("…")))+"…";
            text=font.width(compact)<=available?compact:"";
        }
        LABELS.put(b,new Label(full,text));if(!text.equals(b.getMessage().getString()))b.setMessage(Component.literal(text));
    }
    private static Panel panel(Screen s,boolean right){
        var g=(ContainerScreenAccessor)s;
        int l=g.remembertoriesLeft(),r=l+g.remembertoriesWidth();
        // Keep the panels inside the free screen area, even with a small window.
        int room=right?s.width-r-8:l-8;
        int width=Math.min(166,Math.max(0,room));
        // Top-left gear and panel toggle occupy y=4..46. Both headings
        // start below that reserved area, on exactly the same baseline.
        int y=Math.max(50,g.remembertoriesTop());
        int height=Math.clamp((s.height-y-15-12-4)/5,0,20);
        return new Panel(right?r+4:l-4-width,y,width,3,height);
    }
    private static boolean leftRow(int row){return row==0||row==22||row==44||row==154||row==176;}
    private static void position(AbstractWidget b,Panel p,int row,int col,int percent,boolean visible){
        int left=p.x()+p.width()*col/100;
        int right=p.x()+p.width()*(col+percent)/100;
        b.setRectangle(Math.max(1,right-left-(col+percent==100?0:3)),p.buttonHeight(),left,p.y()+15+row*(p.buttonHeight()+p.gap()));
        b.visible=visible&&p.width()>=24&&p.buttonHeight()>=12;
        if(b.visible)fit(b,b.getWidth());
    }
    static void place(Screen screen,List<AbstractWidget> widgets,List<int[]> positions,boolean visible){
        var left=panel(screen,false);var right=panel(screen,true);
        for(int i=0;i<widgets.size();i++){
            var b=widgets.get(i);int[] pos=positions.get(i);
            int row=pos[1],col=pos[0],w=pos[2];
            if(leftRow(row)){
                int index=switch(row){case 0->0;case 22->1;case 44->2;case 154->3;case 176->4;default->0;};
                position(b,left,index,col,w,visible);
            }else{
                // Preview, enabled state and dropping are distinct; destructive actions at bottom.
                int index=switch(row){case 66->col==0?0:1;case 110->2;case 132->3;case 198->4;default->0;};
                position(b,right,index,0,100,visible);
            }
        }
    }
    static void render(Screen s,Font font,GuiGraphicsExtractor g,List<AbstractWidget> widgets,boolean empty,String message){
        var left=panel(s,false);var right=panel(s,true);
        heading(g,font,left,"Saved inventories");
        if(empty){
            if(left.width()>=24&&left.buttonHeight()>=12)g.centeredText(font,font.plainSubstrByWidth("No saves",left.width()),left.x()+left.width()/2,left.y()+15+2*(left.buttonHeight()+left.gap()),0xFFBBBBBB);
        }else heading(g,font,right,"Selected profile");
        if(message.isEmpty()||message.equals("Saved"))return;
        var p=empty?left:right;
        int bottom=p.y()+15;
        for(var b:widgets)if(b.visible&&b.getX()>=p.x()&&b.getX()<p.x()+p.width())bottom=Math.max(bottom,b.getY()+b.getHeight());
        if(bottom+12<=s.height)g.centeredText(font,font.plainSubstrByWidth(message,p.width()),p.x()+p.width()/2,bottom+3,0xFFFFDD90);
    }
    private static void heading(GuiGraphicsExtractor g,Font f,Panel p,String text){
        if(p.width()<24||p.buttonHeight()<12)return;
        g.centeredText(f,f.plainSubstrByWidth(text,p.width()),p.x()+p.width()/2,p.y(),0xFFEDEDED);
        g.fill(p.x(),p.y()+11,p.x()+p.width(),p.y()+12,0x70FFFFFF);
    }
}
