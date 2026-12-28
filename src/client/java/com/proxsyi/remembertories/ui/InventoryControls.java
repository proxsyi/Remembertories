package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class InventoryControls {
    private static final Map<Screen,InventoryControls> INSTANCES=new WeakHashMap<>();
    private static boolean expanded=true;
    private enum Mode { NORMAL, SAVE, PICK, PREFER, LOCK }
    private final Minecraft client;
    private final Screen screen;
    private final RemembertoriesClient controller;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private final ContainerScreenAccessor geometry;
    private final Button save, toggle, prev, next, prefer, lock, manage, accept, cancel;
    private final EditBox name;
    private Mode mode=Mode.NORMAL;
    private final LinkedHashSet<Integer> selected=new LinkedHashSet<>();
    private ItemSpec chosen=ItemSpec.EMPTY;
    private String feedback="";
    private int rowX,rowY, rowWidth;
    private boolean consumedClick;
    private Boolean dragLock;
    private final Set<Integer> dragVisited=new HashSet<>();
    private double dragX,dragY;
    private int saveIndex=-1;
    private InventoryPreferences saveScope;

    public static void attach(Minecraft client, Screen screen, RemembertoriesClient controller,
                              PreferenceStore store, BackgroundSorter sorter, int firstIndex) {
        if(InventoryCloseState.consume())expanded=false;
        InventoryCloseState.attach(screen);
        var widgets=Screens.getWidgets(screen);
        var c=new InventoryControls(client,screen,controller,store,sorter,
            (Button)widgets.get(firstIndex),(Button)widgets.get(firstIndex+1),
            (Button)widgets.get(firstIndex+2),(Button)widgets.get(firstIndex+3));
        INSTANCES.put(screen,c);
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->!c.click(event));
        ScreenMouseEvents.allowMouseRelease(screen).register((s,event)->{
            boolean consumed=c.consumedClick;c.consumedClick=false;c.dragLock=null;c.dragVisited.clear();return !consumed;
        });
        ScreenMouseEvents.allowMouseDrag(screen).register((s,event,dx,dy)->!c.dragLocked(event));
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,event)->{
            if(c.mode==Mode.SAVE){
                if(event.key()==InputConstants.KEY_ESCAPE){c.cancelEdit();return false;}
                if(event.key()==InputConstants.KEY_RETURN||event.key()==InputConstants.KEY_NUMPADENTER){c.accept();return false;}
                if(c.name.isFocused())c.name.keyPressed(event);
                return false;
            }
            if(s.getFocused() instanceof EditBox edit&&edit.isFocused()){
                if(event.key()==InputConstants.KEY_ESCAPE){s.clearFocus();return false;}
                edit.keyPressed(event);return false;
            }
            return true;
        });
        ScreenEvents.afterTick(screen).register(s->c.refresh());
        ScreenEvents.remove(screen).register(INSTANCES::remove);
        SlotPreferenceDisplay.attach(screen,store);
        PreferenceContextActions.attach(screen,store,sorter);
        TypeChoiceControls.attach(screen);
        SortNowKey.attach(screen,controller,sorter);
        DeathInventoryControls.attach(client,screen,controller,store,sorter);
        c.refresh();
    }
    private InventoryControls(Minecraft client, Screen screen, RemembertoriesClient controller,
                              PreferenceStore store, BackgroundSorter sorter, Button save,
                              Button toggle, Button prev, Button next) {
        this.client=client;this.screen=screen;this.controller=controller;this.store=store;
        this.sorter=sorter;this.save=save;this.toggle=toggle;this.prev=prev;this.next=next;
        geometry=(ContainerScreenAccessor)screen;
        prefer=button("Prefer",()->beginPreference(screen));
        lock=button("Lock",()->{PreviewMode.set(this.controller,false);mode=Mode.LOCK;dragLock=null;dragVisited.clear();selected.clear();selected.addAll(this.store.get().lockedSlots);feedback="";refresh();});
        ButtonAccents.attach(screen,prefer,lock);
        manage=button("",()->{PreviewMode.set(controller,false);client.gui.setScreen(new ModMenuSettingsScreen(screen,store,sorter));});
        SettingsGlyph.attach(screen,manage);
        UiTips.set(manage,"Open Remembertories settings");
        accept=button("✓",this::accept);
        cancel=button("×",this::cancelEdit);
        name=new EditBox(client.font,0,0,100,20,Component.literal("Inventory name"));
        name.setMaxLength(64);
        Screens.getWidgets(screen).add(name);
        InventoryExtras.attach(client,screen,controller,store,sorter);
        UiTips.set(save,"Capture your current Inventory items in the selected saved profile.\n? New Profile creates a separate save.");
        UiTips.set(toggle,"Show or hide Remembertories controls");
        UiTips.set(prefer,"Choose a slot and preferred items.");
        UiTips.set(lock,"Click or drag to lock slots.");
        UiTips.set(prev,"Preview the previous saved inventory.");
        UiTips.set(next,"Preview the next saved inventory.");
        UiTips.set(accept,"Save your choices and return to the inventory.");
        UiTips.set(cancel,"Discard these changes.");
        for(var button:List.of(save,toggle,prefer,lock,manage))UiTips.delay(button);
    }
    private Button button(String text,Runnable action){
        var b=Button.builder(Component.literal(text),x->action.run()).bounds(0,0,20,20).build();
        Screens.getWidgets(screen).add(b);return b;
    }
    static void beginPreference(Screen screen){
        var c=INSTANCES.get(screen);if(c==null||c.store.unavailable())return;
        PreviewMode.set(c.controller,false);c.mode=Mode.PICK;c.selected.clear();c.chosen=ItemSpec.EMPTY;
        SlotPreferenceEditor.start(screen);TypeChoiceControls.reset(screen);c.feedback="";screen.clearFocus();c.refresh();
    }
    public static boolean editing(Screen screen){
        var c=INSTANCES.get(screen);
        return c!=null&&(c.mode!=Mode.NORMAL||screen.getFocused() instanceof EditBox edit&&edit.isFocused());
    }
    public static void save(Minecraft client,Screen screen,RemembertoriesClient controller){
        var c=INSTANCES.get(screen);if(c==null)return;
        int idx=KitSelection.current(c.store);
        if(idx<0&&!c.store.get().layouts.isEmpty())idx=0;
        beginSave(screen,idx,null);
    }
    static void newProfile(Screen screen){beginSave(screen,-1,null);}
    static void beginSave(Screen screen,int index,String draftName){
        var c=INSTANCES.get(screen);
        if(c==null||c.store.unavailable())return;
        var p=c.store.get();if(index>=p.layouts.size()||index< -1)return;
        PreviewMode.set(c.controller,false);c.mode=Mode.SAVE;c.feedback="";
        c.saveScope=p;c.saveIndex=index;
        String suggested;
        if(index>=0)suggested=draftName==null?p.layouts.get(index).name():draftName;
        else{
            int candidate=p.layouts.size()+1;
            suggested="Inventory "+candidate;
            while(c.hasName(suggested,-1))suggested="Inventory "+(++candidate);
        }
        c.name.setValue(suggested);c.refresh();
        screen.setFocused(c.name);c.name.setFocused(true);
        c.name.setCursorPosition(suggested.length());c.name.setHighlightPos(0);
    }
    public static void toggle(Minecraft client,Screen screen,RemembertoriesClient controller){
        var c=INSTANCES.get(screen);if(c==null)return;
        expanded=!expanded;PreviewMode.set(controller,false);c.cancelEdit();
    }
    private void cancelEdit(){
        mode=Mode.NORMAL;saveScope=null;saveIndex=-1;selected.clear();SlotPreferenceEditor.start(screen);feedback="";screen.clearFocus();refresh();
    }
    private boolean hasName(String name,int except){
        var layouts=store.get().layouts;
        for(int i=0;i<layouts.size();i++)if(i!=except&&layouts.get(i).name().equalsIgnoreCase(name))return true;
        return false;
    }
    private void place(AbstractWidget b,int x,int y,int w,boolean visible){
        b.setRectangle(w,20,x,y);b.visible=visible;b.active=visible;
    }
    private void refresh(){
        if(client.player==null)return;
        int left=geometry.remembertoriesLeft(), top=geometry.remembertoriesTop();
        int right=left+geometry.remembertoriesWidth(), bottom=0;
        var slots=InventoryView.slots(client.player);
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=slots[i];
            if(slot!=null)bottom=Math.max(bottom,slot.y+16);
        }
        rowWidth=Math.min(176,screen.width);
        rowX=Math.clamp(left,0,Math.max(0,screen.width-rowWidth));
        boolean multiple=store.get().layouts.size()>1;
        boolean sideArrows=!expanded&&left>=24&&screen.width-right>=24;
        int reserve=multiple&&!KitSelection.auto()&&!sideArrows?42:20;
        rowY=Math.clamp(top+bottom+13,0,Math.max(0,screen.height-reserve));
        int x=rowX,y=rowY;
        boolean normal=mode==Mode.NORMAL, editing=mode!=Mode.NORMAL;
        place(save,x+50,y,76,normal);
        save.setMessage(Component.literal("Save Profile"));
        place(prefer,x,y,48,normal);
        place(lock,x+128,y,48,normal);
        place(manage,4,4,20,true);manage.active=normal;
        place(toggle,4,26,20,true);toggle.active=normal;
        toggle.setMessage(Component.literal(expanded?"−":"+"));
        boolean arrows=normal&&multiple&&!KitSelection.auto();
        int arrowCenter=x+88,arrowY=y+22;
        if(sideArrows){
            int sideY=Math.clamp(top+bottom/2-10,0,Math.max(0,screen.height-20));
            place(prev,left-24,sideY,20,arrows);
            place(next,right+4,sideY,20,arrows);
        }else{
            place(prev,arrowCenter-22,arrowY,20,arrows);
            place(next,arrowCenter+2,arrowY,20,arrows);
        }
        place(name,x,y,rowWidth-94,editing&&mode==Mode.SAVE);
        place(accept,x+rowWidth-92,y,42,editing);
        place(cancel,x+rowWidth-48,y,48,editing);
        accept.setMessage(Component.literal(mode==Mode.SAVE?"Save":"Done"));
        cancel.setMessage(Component.literal("Cancel"));
        accept.active=editing && (mode==Mode.SAVE || mode==Mode.LOCK || (mode==Mode.PREFER&&SlotPreferenceEditor.slot(screen)>=0));
        if(store.unavailable()){save.active=false;prefer.active=false;lock.active=false;accept.active=false;}
        InventoryExtras.refresh(screen,expanded&&normal);
        PreviewOverlay.editing(screen,mode!=Mode.NORMAL);
        PreferenceContextActions.editing(screen,mode!=Mode.NORMAL);
        TypeChoiceControls.show(screen,mode==Mode.PREFER,rowX,rowY,rowWidth-94,SlotPreferenceEditor.items(screen).size());
    }
    private void accept(){
        if(store.unavailable()||client.player==null)return;
        var p=store.get();
        if(mode==Mode.SAVE){
            if(p!=saveScope||saveIndex>=p.layouts.size()){feedback="Profile changed; reopen Save.";return;}
            String entered=name.getValue().trim();
            if(entered.isEmpty()||hasName(entered,saveIndex)){feedback="Choose a unique profile name";return;}
            if(saveIndex<0&&p.layouts.size()>=100){feedback="Profile limit reached";return;}
            int index=saveIndex<0?p.layouts.size():saveIndex;
            var old=saveIndex<0?null:p.layouts.get(index);
            var snapshot=InventoryView.remember(client.player);
            if(snapshot.stream().anyMatch(ItemSpec::incomplete)){feedback="An item has unsupported or oversized data.";return;}
            var saved=new InventoryPreferences.Layout(entered,snapshot,old==null||old.enabled());
            if(old==null)p.layouts.add(saved);else p.layouts.set(index,saved);
            if(!store.save()){
                if(old==null)p.layouts.remove(index);else p.layouts.set(index,old);
                feedback="Could not save profile";return;
            }
            if(old!=null&&!old.name().equals(entered)){
                if(DropPreferences.layout(client,store,old.name())){
                    if(DropPreferences.setLayout(client,store,entered,true))DropPreferences.setLayout(client,store,old.name(),false);
                }
                if(!KitSelection.auto()&&old.name().equals(KitSelection.selectedName()))KitSelection.select(entered);
            }
            controller.preview(index);
            KitSelection.selected(store,InventoryView.remember(client.player));
            sorter.invalidate();mode=Mode.NORMAL;saveScope=null;saveIndex=-1;selected.clear();screen.clearFocus();
            InventoryExtras.profileSaved(screen,index);refresh();return;
        }else if(mode==Mode.PREFER){
            if(!SlotPreferenceEditor.apply(screen,p)){feedback="Rule limit reached";return;}
        }else if(mode==Mode.LOCK){
            p.lockedSlots=new HashSet<>(selected);
        }
        feedback=store.save()?"Saved":"Could not save";
        sorter.invalidate();mode=Mode.NORMAL;selected.clear();screen.clearFocus();InventoryExtras.contentsChanged(screen);refresh();
    }
    private boolean click(MouseButtonEvent event){
        if(mode==Mode.NORMAL || mode==Mode.SAVE || client.player==null ||
            !client.player.inventoryMenu.getCarried().isEmpty())return false;
        int left=geometry.remembertoriesLeft(),top=geometry.remembertoriesTop();
        var slots=InventoryView.slots(client.player);
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=slots[i];
            if(slot==null||event.x()<left+slot.x||event.x()>=left+slot.x+16||
                event.y()<top+slot.y||event.y()>=top+slot.y+16)continue;
            if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)return false;
            var p=store.get();
            if(mode==Mode.LOCK){
                dragLock=!selected.contains(i);dragVisited.clear();
                setDraggedLock(i);dragX=event.x();dragY=event.y();
            }else if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT&&(mode==Mode.PICK||mode==Mode.PREFER)&&PreferenceContextActions.removeSlot(screen,store,sorter,i)){
                SlotPreferenceEditor.start(screen);selected.clear();mode=Mode.PICK;feedback="Preferred slot cleared";
            }else if(mode==Mode.PICK){
                if(!p.lockedSlots.contains(i)){
                    SlotPreferenceEditor.select(screen,p,i);selected.clear();selected.add(i);mode=Mode.PREFER;
                }else feedback="Unlock this slot first.";
            }else if(mode==Mode.PREFER){
                var spec=InventoryView.spec(client.player,slot.getItem());
                if(spec.incomplete()){feedback="Item data cannot be saved.";consumedClick=true;refresh();return true;}
                if(!spec.empty()){
                    if(TypeChoiceControls.type(screen))spec=TypeSort.selector(spec);
                    if(spec==null||spec.empty())feedback="Choose food, armor or a weapon.";
                    else feedback=SlotPreferenceEditor.toggle(screen,spec)?"":"Maximum four preferred items.";
                }
            }
            consumedClick=true;refresh();return true;
        }
        return false;
    }
    private void setDraggedLock(int slot){
        if(dragLock==null||!dragVisited.add(slot))return;
        if(dragLock)selected.add(slot);else selected.remove(slot);
    }
    private boolean dragLocked(MouseButtonEvent event){
        if(mode!=Mode.LOCK||dragLock==null||client.player==null||event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
        double endX=event.x(),endY=event.y(),dx=endX-dragX,dy=endY-dragY;
        int steps=Math.max(1,Math.min(200,(int)Math.ceil(Math.max(Math.abs(dx),Math.abs(dy))/8)));
        var slots=InventoryView.slots(client.player);
        for(int n=1;n<=steps;n++){
            double x=dragX+dx*n/steps,y=dragY+dy*n/steps;
            for(int i=0;i<slots.length;i++){
                var slot=slots[i];if(slot==null)continue;
                int sx=geometry.remembertoriesLeft()+slot.x,sy=geometry.remembertoriesTop()+slot.y;
                if(x>=sx&&x<sx+16&&y>=sy&&y<sy+16)setDraggedLock(i);
            }
        }
        dragX=endX;dragY=endY;refresh();return true;
    }
    public static void draw(Screen screen,GuiGraphicsExtractor g) {
        var c=INSTANCES.get(screen);if(c==null||c.client.player==null)return;
        c.render(g);
    }
    private void render(GuiGraphicsExtractor g){
        var p=store.get();
        DeathInventoryControls.draw(screen,g);
        int left=geometry.remembertoriesLeft(),top=geometry.remembertoriesTop();
        Set<Integer> preferred=new HashSet<>();
        for(var rule:p.rules){
            if(mode==Mode.PREFER&&rule.condition()==InventoryPreferences.Condition.ALWAYS&&rule.slots().contains(SlotPreferenceEditor.slot(screen)))continue;
            preferred.addAll(rule.slots());
        }
        var slots=InventoryView.slots(client.player);
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=slots[i];
            if(slot==null)continue;
            int x=left+slot.x,y=top+slot.y;
            boolean locked=mode==Mode.LOCK?selected.contains(i):p.lockedSlots.contains(i);
            boolean draftPreferred=mode==Mode.PREFER&&selected.contains(i);
            if(locked||preferred.contains(i)||draftPreferred){
                int color=locked?0xFFFF5555:draftPreferred?0xFFFFE99B:0xFFFFC74D;
                int shadow=locked?0xFF8B2323:draftPreferred?0xFFAD8134:0xFF99651B;
                int tint=locked?0x33FF2020:draftPreferred?0x28FFE99B:0x36FFC74D;
                g.fill(x,y,x+16,y+16,tint);
                // Pixel-beveled frame uses Minecraft's familiar slot shading.
                g.fill(x-1,y-1,x+17,y,color);g.fill(x-1,y,x,y+16,color);
                g.fill(x-1,y+16,x+17,y+17,shadow);g.fill(x+16,y,x+17,y+16,shadow);
                g.fill(x,y,x+3,y+1,color);g.fill(x,y,x+1,y+3,color);
                g.fill(x+13,y+15,x+16,y+16,shadow);g.fill(x+15,y+13,x+16,y+16,shadow);
                if(draftPreferred)g.text(client.font,"→",x+1,y+1,color,true);
            }
        }
        InventoryExtras.draw(screen,g);
        if(mode==Mode.NORMAL){
            int chosen=KitSelection.current(store);
            if(!PreviewMode.active(controller)&&chosen>=0&&chosen<p.layouts.size()){
                String suffix="  ("+(chosen+1)+"/"+p.layouts.size()+")";
                String title=client.font.plainSubstrByWidth(p.layouts.get(chosen).name(),
                    Math.max(1,geometry.remembertoriesWidth()-client.font.width(suffix)-6))+suffix;
                g.centeredText(client.font,title,left+geometry.remembertoriesWidth()/2,Math.max(2,top-12),0xFFFFFFFF);
            }
            return;
        }
        String hint=switch(mode){
            case SAVE->saveIndex<0?"New profile":"Save profile";
            case PICK->"1 / 2   Choose a slot";
            case PREFER->"2 / 2   Choose preferred items";
            case LOCK->"Lock / unlock slots";
            default->"";
        };
        String detail=switch(mode){
            case SAVE->feedback.isEmpty()?(saveIndex<0?"Name a new saved profile.":"Save the current items into this profile."):feedback;
            case PICK->feedback.isEmpty()?"Click the destination inventory slot.":feedback;
            case PREFER->feedback.isEmpty()?"Click up to four items in priority order. Click again to remove.":feedback;
            case LOCK->"Click a slot to toggle. Red means locked.";
            default->"";
        };
        if(!hint.isEmpty()){
            int hintX=Math.max(2,(screen.width-client.font.width(hint))/2);
            int detailX=Math.max(2,(screen.width-client.font.width(detail))/2);
            int hintY=Math.max(25,top-25);
            if(hintY+20>top)hintY=Math.max(0,top-22);
            g.fill(Math.min(hintX,detailX)-3,hintY-2,Math.max(hintX+client.font.width(hint),detailX+client.font.width(detail))+3,hintY+21,0xD0101010);
            g.text(client.font,hint,hintX,hintY,0xFFFFFFFF,true);
            g.text(client.font,detail,detailX,hintY+11,0xFFD6D6D6,true);
        }
        if(mode==Mode.LOCK){
            g.text(client.font,selected.size()+" locked",rowX+3,rowY+6,0xFFFF7777,true);
        }
    }
}
