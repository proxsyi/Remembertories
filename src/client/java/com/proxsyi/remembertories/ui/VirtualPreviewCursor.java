package com.proxsyi.remembertories.ui;

import java.util.*;
import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.InventoryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Independent saved-layout cursor. A held item never disappears from the persisted profile. */
final class VirtualPreviewCursor {
    private static final Map<Screen,State> STATES=new WeakHashMap<>();
    private static final class State {
        final RemembertoriesClient controller;
        final InventoryPreferences prefs;
        final int index,hole;
        InventoryPreferences.Layout persisted;
        ArrayList<ItemSpec> draft;
        ItemSpec held;
        Map<Integer,ItemSpec> display;
        boolean drag;
        State(RemembertoriesClient c,InventoryPreferences p,int i,InventoryPreferences.Layout l,int source){
            controller=c;prefs=p;index=i;persisted=l;hole=source;
            draft=new ArrayList<>(l.slots());held=draft.set(source,ItemSpec.EMPTY);drag=true;
            updateDisplay();
        }
        void updateDisplay(){
            var map=new LinkedHashMap<Integer,ItemSpec>();
            for(int i=0;i<draft.size();i++)if(!draft.get(i).empty())map.put(i,draft.get(i));
            display=Collections.unmodifiableMap(map);
        }
    }
    private VirtualPreviewCursor(){}
    static void clear(RemembertoriesClient controller){STATES.entrySet().removeIf(e->e.getValue().controller==controller);}
    static Map<Integer,ItemSpec> items(Screen screen,Map<Integer,ItemSpec> original){
        var state=STATES.get(screen);
        return state!=null&&valid(state,ModMenuAccess.store())?state.display:original;
    }
    private static boolean valid(State s,PreferenceStore store){
        return store!=null&&!store.unavailable()&&PreviewMode.active(s.controller)&&store.get()==s.prefs
            &&s.index>=0&&s.index<s.prefs.layouts.size()&&s.prefs.layouts.get(s.index)==s.persisted;
    }
    private static int hit(Screen screen,LocalPlayer player,double x,double y){
        var geo=(ContainerScreenAccessor)screen;
        var slots=InventoryView.slots(player);
        for(int i=0;i<slots.length;i++){
            var slot=slots[i];
            if(slot!=null&&x>=geo.remembertoriesLeft()+slot.x&&x<geo.remembertoriesLeft()+slot.x+16
                &&y>=geo.remembertoriesTop()+slot.y&&y<geo.remembertoriesTop()+slot.y+16)return i;
        }return -1;
    }
    private static boolean control(Screen screen,MouseButtonEvent e,boolean holding){
        for(var child:screen.children())if(child instanceof AbstractWidget w&&w.visible&&w.active
                &&e.x()>=w.getX()&&e.x()<w.getX()+w.getWidth()&&e.y()>=w.getY()&&e.y()<w.getY()+w.getHeight()){
            if(!holding||w.getMessage().getString().equals("Stop"))return true;
        }
        return false;
    }
    static boolean click(Screen screen,RemembertoriesClient controller,int index,MouseButtonEvent event){
        if(!PreviewMode.active(controller))return true;
        var player=Minecraft.getInstance().player;var store=ModMenuAccess.store();
        if(player==null||store==null||store.unavailable())return false;
        var state=STATES.get(screen);
        if(state!=null&&!valid(state,store)){STATES.remove(screen);state=null;}
        int target=hit(screen,player,event.x(),event.y());
        if(target<0&&control(screen,event,state!=null))return true;
        // Crafting, forbidden buttons, and empty screen space do nothing.
        PreviewInputRelease.mark(screen);
        if(target<0||(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT))return false;
        if(state==null){
            var prefs=store.get();
            if(index<0||index>=prefs.layouts.size())return false;
            var layout=prefs.layouts.get(index);
            if(!layout.slots().get(target).empty())STATES.put(screen,new State(controller,prefs,index,layout,target));
        }else{
            state.drag=false;
            place(screen,state,target,player,store);
        }
        return false;
    }
    static void release(Screen screen,MouseButtonEvent event){
        var state=STATES.get(screen);var player=Minecraft.getInstance().player;var store=ModMenuAccess.store();
        if(state==null||!state.drag||player==null||!valid(state,store))return;
        state.drag=false;
        int target=hit(screen,player,event.x(),event.y());
        if(target>=0&&target!=state.hole)place(screen,state,target,player,store);
    }
    private static boolean accepts(LocalPlayer player,int target,ItemSpec spec){
        if(spec.empty())return true;
        var dest=InventoryView.slot(player,target);if(dest==null)return false;
        var stack=Ghosts.stack(spec,player);
        return stack.isEmpty()?target<36:dest.mayPlace(stack);
    }
    private static void place(Screen screen,State s,int target,LocalPlayer player,PreferenceStore store){
        if(!valid(s,store)||!accepts(player,target,s.held))return;
        var next=new ArrayList<>(s.draft);
        ItemSpec displaced=next.set(target,s.held);
        // When holding a displaced item, autosave only a complete valid permutation.
        // If the original hole cannot accept it, keep the intermediate arrangement virtual.
        boolean finished=displaced.empty();
        boolean canSave=finished||accepts(player,s.hole,displaced);
        if(canSave){
            var complete=new ArrayList<>(next);
            if(!finished)complete.set(s.hole,displaced);
            var replacement=new InventoryPreferences.Layout(s.persisted.name(),complete,true);
            if(!replacement.equals(s.persisted)){
                s.prefs.layouts.set(s.index,replacement);
                if(!store.save()){
                    s.prefs.layouts.set(s.index,s.persisted);
                    player.sendSystemMessage(Component.literal("Remembertories: could not save the preview change."));return;
                }
                s.persisted=replacement;
                var sorter=ModMenuAccess.sorter();if(sorter!=null)sorter.invalidate();
            }
        }
        if(finished){STATES.remove(screen);return;}
        s.draft=next;s.held=displaced;s.updateDisplay();
    }
    static void draw(Screen screen,GuiGraphicsExtractor g,LocalPlayer player){
        var s=STATES.get(screen);
        if(s==null||!valid(s,ModMenuAccess.store()))return;
        var stack=Ghosts.stack(s.held,player);if(stack.isEmpty())return;
        var client=Minecraft.getInstance();var win=client.getWindow();
        int x=(int)(client.mouseHandler.xpos()*screen.width/win.getScreenWidth())-8;
        int y=(int)(client.mouseHandler.ypos()*screen.height/win.getScreenHeight())-8;
        g.nextStratum();g.fakeItem(stack,x,y);
    }
}
