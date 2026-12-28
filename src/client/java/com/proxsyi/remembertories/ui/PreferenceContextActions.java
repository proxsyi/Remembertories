package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.sort.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

final class PreferenceContextActions {
    private record Popup(int slot,int x,int y,int width,int slotX,int slotY,List<ItemSpec> items){
        boolean contains(double mx,double my){return mx>=x-1&&mx<x+width+1&&my>=y-1&&my<y+22;}
        boolean corridor(double mx,double my){
            return mx>=Math.min(x,slotX)-2&&mx<Math.max(x+width,slotX+16)+2&&
                my>=Math.min(y,slotY)-2&&my<Math.max(y+22,slotY+16)+2;
        }
    }
    private static final Map<Screen,Popup> POPUPS=new WeakHashMap<>();
    private static final Set<Screen> EDITING=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Screen> CONSUMED=Collections.newSetFromMap(new WeakHashMap<>());
    static void attach(Screen screen,PreferenceStore store,BackgroundSorter sorter){
        ScreenEvents.remove(screen).register(s->{POPUPS.remove(s);EDITING.remove(s);CONSUMED.remove(s);});
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->{
            if(EDITING.contains(s)||EmptySlotGhosts.preview(s))return true;
            var popup=POPUPS.get(s);
            if(popup!=null&&popup.contains(event.x(),event.y())){
                if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){
                    int index=(int)(event.x()-popup.x()-2)/18;
                    if(index>=0&&index<popup.items().size())remove(s,store,sorter,popup.slot(),popup.items().get(index));
                }
                CONSUMED.add(s);return false;
            }
            if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)return true;
            var player=Minecraft.getInstance().player;if(player==null)return true;
            var geo=(ContainerScreenAccessor)s;
            for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
                var slot=InventoryView.slot(player,i);if(slot==null)continue;
                int x=geo.remembertoriesLeft()+slot.x,y=geo.remembertoriesTop()+slot.y;
                if(event.x()>=x&&event.x()<x+16&&event.y()>=y&&event.y()<y+16&&remove(s,store,sorter,i,null)){
                    POPUPS.remove(s);CONSUMED.add(s);return false;
                }
            }
            return true;
        });
        ScreenMouseEvents.allowMouseRelease(screen).register((s,event)->!CONSUMED.remove(s));
    }
    static void editing(Screen s,boolean editing){if(editing){EDITING.add(s);POPUPS.remove(s);}else EDITING.remove(s);}
    static int retained(Screen s,int mouseX,int mouseY){
        var p=POPUPS.get(s);return p!=null&&p.corridor(mouseX,mouseY)?p.slot():-1;
    }
    static boolean overPopup(Screen s,int mx,int my){var p=POPUPS.get(s);return p!=null&&p.contains(mx,my);}
    static void show(Screen s,int slot,int x,int y,int width,int slotX,int slotY,List<ItemSpec> items){
        POPUPS.put(s,new Popup(slot,x,y,width,slotX,slotY,List.copyOf(items)));
    }
    static void clear(Screen s){POPUPS.remove(s);}
    static boolean removeSlot(Screen screen,PreferenceStore store,BackgroundSorter sorter,int slot){return remove(screen,store,sorter,slot,null);}
    private static boolean remove(Screen screen,PreferenceStore store,BackgroundSorter sorter,int slot,ItemSpec item){
        if(store.unavailable())return false;
        var prefs=store.get();var old=prefs.rules;
        var updated=new ArrayList<InventoryPreferences.Rule>();boolean changed=false;
        for(var rule:old){
            if(!rule.slots().contains(slot)||(item!=null&&rule.item().match(item)!=100_000)){updated.add(rule);continue;}
            changed=true;var targets=new ArrayList<>(rule.slots());targets.remove(Integer.valueOf(slot));
            if(!targets.isEmpty())updated.add(new InventoryPreferences.Rule(rule.item(),rule.condition(),rule.trigger(),targets));
        }
        if(!changed)return false;
        prefs.rules=updated;
        if(!store.save()){prefs.rules=old;return false;}
        sorter.invalidate();InventoryExtras.contentsChanged(screen);return true;
    }
}
