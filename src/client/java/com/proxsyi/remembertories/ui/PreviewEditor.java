package com.proxsyi.remembertories.ui;

import java.util.*;
import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.InventoryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;

/** Changes the saved layout only. Never issues a container click or modifies the live inventory. */
public final class PreviewEditor {
    private record Pick(RemembertoriesClient controller, InventoryPreferences prefs, int index,
                        InventoryPreferences.Layout layout,int slot){}
    private static final Map<RemembertoriesClient,Integer> INDEX=new WeakHashMap<>();
    private static final Map<Screen,Pick> PICKS=new WeakHashMap<>();
    private static final Set<Screen> DRAGGING=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<Screen,Object> HOOKS=new WeakHashMap<>();
    private PreviewEditor(){}
    static void bind(Screen screen,RemembertoriesClient controller){
        if(screen==null)return;
        var event=net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(screen);
        if(HOOKS.get(screen)==event)return;
        HOOKS.put(screen,event);
        event.register(s->{PreviewMode.set(controller,false);PICKS.remove(s);DRAGGING.remove(s);HOOKS.remove(s);});
        net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseDrag(screen).register((s,e,dx,dy)->!PreviewMode.active(controller));
    }
    public static void select(RemembertoriesClient controller,int index){INDEX.put(controller,index);clear(controller);}
    public static void clear(RemembertoriesClient controller){
        VirtualPreviewCursor.clear(controller);
        PICKS.entrySet().removeIf(e->{if(e.getValue().controller()!=controller)return false;DRAGGING.remove(e.getKey());return true;});
    }
    private static int hit(Screen screen,LocalPlayer player,double x,double y){
        var geo=(ContainerScreenAccessor)screen;
        int left=geo.remembertoriesLeft(),top=geo.remembertoriesTop();
        var slots=InventoryView.slots(player);
        for(int i=0;i<slots.length;i++){
            var slot=slots[i];
            if(slot!=null&&x>=left+slot.x&&x<left+slot.x+16&&y>=top+slot.y&&y<top+slot.y+16)return i;
        }
        return -1;
    }
    static boolean click(Screen screen,RemembertoriesClient controller,MouseButtonEvent event){
        return VirtualPreviewCursor.click(screen,controller,INDEX.getOrDefault(controller,-1),event);
    }
    static void release(Screen screen,MouseButtonEvent event){
        VirtualPreviewCursor.release(screen,event);
    }
    private static boolean accepts(LocalPlayer player,int target,ItemSpec spec){
        if(spec.empty())return true;
        var dest=InventoryView.slot(player,target);
        if(dest==null)return false;
        var stack=Ghosts.stack(spec,player);
        // Unavailable modded items remain movable between ordinary slots without losing their identity.
        return stack.isEmpty()?target<36:dest.mayPlace(stack);
    }
    private static void swap(Screen screen,Pick pick,int target,LocalPlayer player){
        var store=ModMenuAccess.store();
        if(store==null||store.unavailable()||store.get()!=pick.prefs()||pick.index()<0||pick.index()>=pick.prefs().layouts.size()
                ||pick.prefs().layouts.get(pick.index())!=pick.layout()||!PreviewMode.active(pick.controller())){
            PICKS.remove(screen);return;
        }
        var slots=new ArrayList<>(pick.layout().slots());
        if(!accepts(player,target,slots.get(pick.slot()))||!accepts(player,pick.slot(),slots.get(target)))return;
        Collections.swap(slots,pick.slot(),target);
        var replacement=new InventoryPreferences.Layout(pick.layout().name(),slots,true);
        pick.prefs().layouts.set(pick.index(),replacement);
        if(!store.save()){
            pick.prefs().layouts.set(pick.index(),pick.layout());
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Remembertories: could not save the preview change."));
            return;
        }
        PICKS.remove(screen);
        var sorter=ModMenuAccess.sorter();if(sorter!=null)sorter.invalidate();
    }
    static void drawSelection(Screen screen,GuiGraphicsExtractor g,int left,int top,LocalPlayer player){
        VirtualPreviewCursor.draw(screen,g,player);
    }
}
