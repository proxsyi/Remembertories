package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.ItemSpec;
import com.proxsyi.remembertories.sort.InventoryView;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import java.util.*;

/** An editable saved layout replaces the rendered player inventory while previewing. */
public final class PreviewOverlay {
    private record Frame(int left,int top,int width,String title,Map<Integer,ItemSpec> items,LocalPlayer player){}
    private static final Map<Screen,Frame> FRAMES=new WeakHashMap<>();
    private static final Set<Screen> EDITING=Collections.newSetFromMap(new WeakHashMap<>());
    private PreviewOverlay(){}
    public static void attach(Screen screen){
        ScreenEvents.afterForeground(screen).register((s,g,x,y,d)->render(s,g));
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
        String legend="Preview • click or drag to edit";
        int half=Math.max(font.width(frame.title()),font.width(legend))/2+5;
        g.fill(center-half,nameY-3,center+half,nameY+20,0xD0111111);
        g.centeredText(font,frame.title(),center,nameY,0xFFFFFFFF);
        g.centeredText(font,legend,center,nameY+11,0xFFD9CEAF);
        g.nextStratum();
        var slots=InventoryView.slots(frame.player());
        for(int i=0;i<slots.length;i++){
            var slot=slots[i];
            if(slot==null)continue;
            // Vanilla count shadows can extend beyond the 16x16 item interior.
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                net.minecraft.client.gui.screens.inventory.InventoryScreen.INVENTORY_LOCATION,
                frame.left()+slot.x-1,frame.top()+slot.y-1,slot.x-1,slot.y-1,19,19,256,256);
        }
        g.nextStratum();
        for(var entry:VirtualPreviewCursor.items(screen,frame.items()).entrySet()){
            var slot=slots[entry.getKey()];
            if(slot!=null)PreviewPulse.draw(g,entry.getValue(),frame.left()+slot.x,frame.top()+slot.y,true);
        }
        PreviewEditor.drawSelection(screen,g,frame.left(),frame.top(),frame.player());
    }
}
