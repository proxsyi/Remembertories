package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.ItemSpec;
import com.proxsyi.remembertories.sort.InventoryView;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.inventory.Slot;
import java.util.*;

/** Clear native empty-slot pictograms only where a remembered item replaces them. */
public final class EmptySlotGhosts {
    private static final Map<Screen,Map<Integer,ItemSpec>> NORMAL=new WeakHashMap<>();
    private static final Set<Screen> PREVIEW=Collections.newSetFromMap(new WeakHashMap<>());
    private EmptySlotGhosts(){}
    public static void attach(Screen screen){
        ScreenEvents.afterForeground(screen).register((s,g,mx,my,d)->draw(s,g));
        ScreenEvents.remove(screen).register(s->{NORMAL.remove(s);PREVIEW.remove(s);});
    }
    public static void update(Screen screen,Map<Integer,ItemSpec> items,boolean preview){
        if(preview){NORMAL.remove(screen);PREVIEW.add(screen);}
        else{PREVIEW.remove(screen);NORMAL.put(screen,items);}
    }
    public static boolean preview(Screen screen){return PREVIEW.contains(screen);}
    public static void clear(Screen screen){NORMAL.remove(screen);PREVIEW.remove(screen);}
    public static void slotBackground(GuiGraphicsExtractor g,int left,int top,Slot slot){
        // Same UV region as vanilla InventoryScreen, including texture-pack changes.
        g.blit(RenderPipelines.GUI_TEXTURED,InventoryScreen.INVENTORY_LOCATION,
            left+slot.x,top+slot.y,slot.x,slot.y,16,16,256,256);
    }
    private static void draw(Screen screen,GuiGraphicsExtractor g){
        var items=NORMAL.get(screen);var player=Minecraft.getInstance().player;
        if(items==null||player==null)return;
        var geo=(ContainerScreenAccessor)screen;
        int left=geo.remembertoriesLeft(),top=geo.remembertoriesTop();
        boolean cleared=false;
        var slots=InventoryView.slots(player);
        for(var item:items.entrySet()){
            var slot=slots[item.getKey()];
            if(slot==null||!slot.getItem().isEmpty()||slot.getNoItemIcon()==null)continue;
            if(!cleared){g.nextStratum();cleared=true;}
            slotBackground(g,left,top,slot);
            PreviewPulse.draw(g,item.getValue(),left+slot.x,top+slot.y,false);
        }
    }
}
