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
        if(!PreviewMode.active(controller))return true;
        var client=Minecraft.getInstance();var player=client.player;
        if(player==null)return false;
        int target=hit(screen,player,event.x(),event.y());
        var geo=(ContainerScreenAccessor)screen;
        // Never let a preview click operate on live armor, crafting, or inventory slots.
        boolean inside=event.x()>=geo.remembertoriesLeft()&&event.x()<geo.remembertoriesLeft()+geo.remembertoriesWidth()
            &&event.y()>=geo.remembertoriesTop()&&event.y()<geo.remembertoriesTop()+166;
        if(target<0&&!inside)return true;
        PreviewInputRelease.mark(screen);
        if(event.button()!=0){PICKS.remove(screen);DRAGGING.remove(screen);return false;}
        if(target<0)return false;
        var store=ModMenuAccess.store();
        if(store==null||store.unavailable())return false;
        var prefs=store.get();int index=INDEX.getOrDefault(controller,-1);
        if(index<0||index>=prefs.layouts.size())return false;
        var layout=prefs.layouts.get(index);
        var pick=PICKS.get(screen);
        if(pick!=null&&pick.controller()==controller&&pick.prefs()==prefs&&pick.index()==index&&pick.layout()==layout){
            if(pick.slot()!=target)swap(screen,pick,target,player);
            else PICKS.remove(screen);
            DRAGGING.remove(screen);
        }else if(!layout.slots().get(target).empty()){
            PICKS.put(screen,new Pick(controller,prefs,index,layout,target));DRAGGING.add(screen);
        }else{PICKS.remove(screen);DRAGGING.remove(screen);}
        return false;
    }
    static void release(Screen screen,MouseButtonEvent event){
        if(!DRAGGING.remove(screen))return;
        var pick=PICKS.get(screen);var player=Minecraft.getInstance().player;
        if(pick==null||player==null||!PreviewMode.active(pick.controller()))return;
        int target=hit(screen,player,event.x(),event.y());
        if(target>=0&&target!=pick.slot())swap(screen,pick,target,player);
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
        var picked=PICKS.get(screen);if(picked==null||!PreviewMode.active(picked.controller()))return;
        var slot=InventoryView.slot(player,picked.slot());if(slot==null)return;
        int x=left+slot.x,y=top+slot.y;
        g.nextStratum();int c=0xFFFFD268;
        g.fill(x-1,y-1,x+17,y,c);g.fill(x-1,y+16,x+17,y+17,c);
        g.fill(x-1,y,x,y+16,c);g.fill(x+16,y,x+17,y+16,c);
    }
}
