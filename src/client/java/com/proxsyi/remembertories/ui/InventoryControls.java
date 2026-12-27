package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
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

    public static void attach(Minecraft client, Screen screen, RemembertoriesClient controller,
                              PreferenceStore store, BackgroundSorter sorter, int firstIndex) {
        var widgets=Screens.getWidgets(screen);
        var c=new InventoryControls(client,screen,controller,store,sorter,
            (Button)widgets.get(firstIndex),(Button)widgets.get(firstIndex+1),
            (Button)widgets.get(firstIndex+2),(Button)widgets.get(firstIndex+3));
        INSTANCES.put(screen,c);
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->!c.click(event));
        ScreenMouseEvents.allowMouseRelease(screen).register((s,event)->{
            boolean consumed=c.consumedClick;c.consumedClick=false;return !consumed;
        });
        ScreenEvents.afterTick(screen).register(s->c.refresh());
        ScreenEvents.remove(screen).register(INSTANCES::remove);
        c.refresh();
    }
    private InventoryControls(Minecraft client, Screen screen, RemembertoriesClient controller,
                              PreferenceStore store, BackgroundSorter sorter, Button save,
                              Button toggle, Button prev, Button next) {
        this.client=client;this.screen=screen;this.controller=controller;this.store=store;
        this.sorter=sorter;this.save=save;this.toggle=toggle;this.prev=prev;this.next=next;
        geometry=(ContainerScreenAccessor)screen;
        prefer=button("Prefer",()->{mode=Mode.PICK;selected.clear();chosen=ItemSpec.EMPTY;feedback="";refresh();});
        lock=button("Lock",()->{mode=Mode.LOCK;feedback="";refresh();});
        manage=button("⚙",()->InventoryExtras.toggle(client,screen,controller,store,sorter));
        manage.setTooltip(Tooltip.create(Component.literal("Manage layouts, priority, conditions and settings")));
        accept=button("✓",this::accept);
        cancel=button("×",()->{mode=Mode.NORMAL;selected.clear();feedback="";screen.clearFocus();refresh();});
        name=new EditBox(client.font,0,0,100,20,Component.literal("Inventory name"));
        name.setMaxLength(64);
        Screens.getWidgets(screen).add(name);
        InventoryExtras.attach(client,screen,controller,store,sorter);
        save.setTooltip(Tooltip.create(Component.literal("Save the current inventory layout")));
        toggle.setTooltip(Tooltip.create(Component.literal("Show or hide Remembertories controls")));
        prefer.setTooltip(Tooltip.create(Component.literal("Choose an item, then click preferred inventory slots")));
        lock.setTooltip(Tooltip.create(Component.literal("Click slots to lock or unlock them")));
    }
    private Button button(String text,Runnable action){
        var b=Button.builder(Component.literal(text),x->action.run()).bounds(0,0,20,20).build();
        Screens.getWidgets(screen).add(b);return b;
    }
    public static void save(Minecraft client,Screen screen,RemembertoriesClient controller){
        var c=INSTANCES.get(screen);if(c==null)return;
        c.mode=Mode.SAVE;c.feedback="";
        int candidate=c.store.get().layouts.size()+1;
        String suggested="Inventory "+candidate;
        while(c.hasName(suggested))suggested="Inventory "+(++candidate);
        c.name.setValue(suggested);c.refresh();
        screen.setFocused(c.name);c.name.setFocused(true);c.name.setHighlightPos(0);
    }
    public static void toggle(Minecraft client,Screen screen,RemembertoriesClient controller){
        var c=INSTANCES.get(screen);if(c==null)return;
        expanded=!expanded;c.mode=Mode.NORMAL;c.selected.clear();c.feedback="";screen.clearFocus();c.refresh();
    }
    private boolean hasName(String name){
        for(var l:store.get().layouts)if(l.name().equalsIgnoreCase(name))return true;
        return false;
    }
    private void place(AbstractWidget b,int x,int y,int w,boolean visible){
        b.setRectangle(w,20,x,y);b.visible=visible;b.active=visible;
    }
    private void refresh(){
        if(client.player==null)return;
        int left=geometry.remembertoriesLeft(), top=geometry.remembertoriesTop();
        int right=left+geometry.remembertoriesWidth(), bottom=0;
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=InventoryView.slot(client.player,i);
            if(slot!=null)bottom=Math.max(bottom,slot.y+16);
        }
        rowWidth=Math.min(176,screen.width);
        rowX=Math.clamp(left,0,Math.max(0,screen.width-rowWidth));
        rowY=Math.clamp(top+bottom+5,0,Math.max(0,screen.height-20));
        int x=rowX,y=rowY;
        boolean normal=expanded&&mode==Mode.NORMAL, editing=expanded&&mode!=Mode.NORMAL;
        place(save,x,y,43,normal);
        save.setMessage(Component.literal("Save"));
        place(prefer,x+45,y,47,normal);
        place(lock,x+94,y,37,normal);
        place(manage,x+133,y,20,normal);
        place(toggle,4,4,21,true);
        toggle.setMessage(Component.literal(expanded?"−":"+"));
        boolean arrows=expanded&&mode==Mode.NORMAL&&store.get().layouts.size()>1;
        place(prev,Math.max(0,left-22),top+Math.max(0,bottom-48),20,arrows);
        place(next,Math.min(Math.max(0,screen.width-20),right+2),top+Math.max(0,bottom-48),20,arrows);
        place(name,x,y,rowWidth-69,editing&&mode==Mode.SAVE);
        place(accept,x+rowWidth-67,y,22,editing);
        place(cancel,x+rowWidth-43,y,20,editing);
        accept.active=editing && (mode==Mode.SAVE || mode==Mode.LOCK || (mode==Mode.PREFER&&!selected.isEmpty()));
        if(store.unavailable()){save.active=false;prefer.active=false;lock.active=false;accept.active=false;}
        InventoryExtras.refresh(screen,normal);
    }
    private void accept(){
        if(store.unavailable()||client.player==null)return;
        var p=store.get();
        if(mode==Mode.SAVE){
            String entered=name.getValue().trim();
            if(entered.isEmpty()||hasName(entered)||p.layouts.size()>=100){feedback="Choose a unique inventory name";return;}
            p.layouts.add(new InventoryPreferences.Layout(entered,InventoryView.remember(client.player),true));
            controller.preview(p.layouts.size()-1);
        }else if(mode==Mode.PREFER){
            if(chosen.empty()||selected.isEmpty()||p.rules.size()>=100)return;
            p.rules.add(0,new InventoryPreferences.Rule(chosen,InventoryPreferences.Condition.ALWAYS,"",List.copyOf(selected)));
        }
        feedback=store.save()?"Saved":"Could not save";
        sorter.invalidate();mode=Mode.NORMAL;selected.clear();screen.clearFocus();refresh();
    }
    private boolean click(MouseButtonEvent event){
        if(!expanded || mode==Mode.NORMAL || mode==Mode.SAVE || client.player==null ||
            !client.player.inventoryMenu.getCarried().isEmpty())return false;
        int left=geometry.remembertoriesLeft(),top=geometry.remembertoriesTop();
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=InventoryView.slot(client.player,i);
            if(slot==null||event.x()<left+slot.x||event.x()>=left+slot.x+16||
                event.y()<top+slot.y||event.y()>=top+slot.y+16)continue;
            if(event.button()!=0&&event.button()!=1)return false;
            var p=store.get();
            if(mode==Mode.LOCK){
                if(!p.lockedSlots.remove(i))p.lockedSlots.add(i);
                store.save();sorter.invalidate();
            }else if(mode==Mode.PICK){
                var spec=InventoryView.spec(client.player,slot.getItem());
                if(!spec.empty()){chosen=spec;mode=Mode.PREFER;}
            }else if(mode==Mode.PREFER){
                if(event.button()==1){
                    // Remove this target from existing rules, retaining every other target.
                    var updated=new ArrayList<InventoryPreferences.Rule>();
                    for(var rule:p.rules){
                        var slots=new ArrayList<>(rule.slots());slots.remove(Integer.valueOf(i));
                        if(!slots.isEmpty())updated.add(new InventoryPreferences.Rule(rule.item(),rule.condition(),rule.trigger(),slots));
                    }
                    p.rules=updated;selected.remove(i);store.save();sorter.invalidate();
                }else if(!p.lockedSlots.contains(i)){
                    if(!selected.remove(i))selected.add(i);
                }
            }
            consumedClick=true;refresh();return true;
        }
        return false;
    }
    public static void draw(Screen screen,GuiGraphicsExtractor g) {
        var c=INSTANCES.get(screen);if(c==null||c.client.player==null)return;
        c.render(g);
    }
    private void render(GuiGraphicsExtractor g){
        var p=store.get();
        int left=geometry.remembertoriesLeft(),top=geometry.remembertoriesTop();
        var ids=InventoryView.ids(client.player);
        Set<Integer> preferred=new HashSet<>();
        for(var rule:p.rules)preferred.addAll(rule.slots());
        for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
            var slot=InventoryView.slot(client.player,i);
            if(slot==null)continue;
            int x=left+slot.x,y=top+slot.y;
            boolean locked=p.lockedSlots.contains(i);
            if(locked||preferred.contains(i)||selected.contains(i)){
                int color=selected.contains(i)?0xFFFFE99B:locked?0xFFFF5555:0xFFFFC74D;
                int shadow=selected.contains(i)?0xFFAD8134:locked?0xFF8B2323:0xFF99651B;
                int tint=selected.contains(i)?0x28FFE99B:locked?0x33FF2020:0x36FFC74D;
                g.fill(x,y,x+16,y+16,tint);
                // Pixel-beveled frame uses Minecraft's familiar slot shading.
                g.fill(x-1,y-1,x+17,y,color);g.fill(x-1,y,x,y+16,color);
                g.fill(x-1,y+16,x+17,y+17,shadow);g.fill(x+16,y,x+17,y+16,shadow);
                g.fill(x,y,x+3,y+1,color);g.fill(x,y,x+1,y+3,color);
                g.fill(x+13,y+15,x+16,y+16,shadow);g.fill(x+15,y+13,x+16,y+16,shadow);
                if(selected.contains(i))g.text(client.font,String.valueOf(new ArrayList<>(selected).indexOf(i)+1),x+1,y+1,color,true);
            }
        }
        InventoryExtras.draw(screen,g);
        if(!expanded||mode==Mode.NORMAL)return;
        String hint=switch(mode){
            case SAVE->feedback;
            case PICK->"Click the item to prioritize";
            case PREFER->"Click preferred slots in order • right click removes";
            case LOCK->"Click slots to lock / unlock";
            default->"";
        };
        if(!hint.isEmpty()){
            int x=Math.max(0,(screen.width-client.font.width(hint))/2);
            int y=Math.max(0,top-12);
            g.fill(x-2,y-2,x+client.font.width(hint)+2,y+10,0xC0101010);
            g.text(client.font,hint,x,y,0xFFFFFFFF,true);
        }
        if(mode==Mode.PREFER && !chosen.empty())Ghosts.draw(g,chosen,rowX+3,rowY+2,false);
    }
}
