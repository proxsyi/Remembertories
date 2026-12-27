package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.ItemSpec;
import com.proxsyi.remembertories.sort.InventoryView;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import java.util.*;

/** Saved-slot badges are separate from the player's solid, full-size real items. */
public final class PreviewOverlay {
    private record Frame(int left,int top,int width,String title,Map<Integer,ItemSpec> items,LocalPlayer player){}
    private static final Map<Screen,Frame> FRAMES=new WeakHashMap<>();
    private static final Set<Screen> EDITING=Collections.newSetFromMap(new WeakHashMap<>());
    private PreviewOverlay(){}
    public static void attach(Screen screen){
        ScreenEvents.afterExtract(screen).register((s,g,x,y,d)->render(s,g));
        ScreenEvents.remove(screen).register(s->{FRAMES.remove(s);EDITING.remove(s);});
    }
    public static void editing(Screen screen,boolean editing){
        if(editing)EDITING.add(screen);else EDITING.remove(screen);
    }
    public static void update(Screen screen,int left,int top,int width,String name,Map<Integer,ItemSpec> items,LocalPlayer player){
        FRAMES.put(screen,new Frame(left,top,width,name,items,player));
    }
    public static void clear(Screen screen){FRAMES.remove(screen);}
    private static void render(Screen screen,GuiGraphicsExtractor g){
        var frame=FRAMES.get(screen);
        if(frame==null||EDITING.contains(screen)||frame.player()!=Minecraft.getInstance().player)return;
        var font=Minecraft.getInstance().font;
        int center=frame.left()+frame.width()/2, nameY=Math.max(2,frame.top()-24);
        String legend="Saved ghost • current solid";
        int half=Math.max(font.width(frame.title()),font.width(legend))/2+5;
        g.fill(center-half,nameY-3,center+half,nameY+20,0xD0111111);
        g.centeredText(font,frame.title(),center,nameY,0xFFFFFFFF);
        g.centeredText(font,legend,center,nameY+11,0xFFD9CEAF);
        for(var entry:frame.items().entrySet()){
            var slot=InventoryView.slot(frame.player(),entry.getKey());
            if(slot==null||slot.getItem().isEmpty())continue;
            int x=frame.left()+slot.x,y=frame.top()+slot.y;
            // Miniature ghost badge, never replacing the real stack or its count.
            g.pose().pushMatrix();
            g.pose().translate(x-1,y-1);
            g.pose().scale(.48f,.48f);
            g.fill(-1,-1,17,17,0xD05F4D21);
            g.fill(-1,-1,17,0,0xFFE0BD62);
            g.fill(-1,0,0,17,0xFFE0BD62);
            PreviewPulse.draw(g,entry.getValue(),0,0,true);
            g.pose().popMatrix();
        }
    }
}
