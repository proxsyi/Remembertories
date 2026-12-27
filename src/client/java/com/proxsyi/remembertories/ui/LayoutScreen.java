package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class LayoutScreen extends Screen {
    private final Screen parent;
    private final RemembertoriesClient controller;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private final boolean saveFirst;
    private EditBox name;
    private int selected = 0, page = 0;
    private String feedback = "";
    private int left, top, rowCount, panelWidth;

    public LayoutScreen(Screen parent, RemembertoriesClient controller, PreferenceStore store,
                        BackgroundSorter sorter, boolean saveFirst) {
        super(Component.literal("Remembertories"));
        this.parent = parent; this.controller = controller; this.store = store;
        this.sorter = sorter; this.saveFirst = saveFirst;
    }

    private Button add(String text, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    private void changed() {
        boolean ok = store.save();
        sorter.invalidate();
        feedback = ok ? "Saved" : "Could not save settings; existing file preserved.";
        rebuildWidgets();
    }

    @Override protected void init() {
        var p = store.get();
        panelWidth = Math.min(340, width - 12);
        left = (width - panelWidth) / 2;
        top = 8;
        rowCount = Math.max(1, (height - 166) / 22);
        if (p.layouts.isEmpty()) { selected = 0; page = 0; }
        else {
            selected = Math.clamp(selected, 0, p.layouts.size()-1);
            page = Math.clamp(page, 0, Math.max(0,(p.layouts.size()-1)/rowCount));
        }
        name = addRenderableWidget(new EditBox(font, left, top+24, panelWidth-94, 20,
                Component.literal("Inventory name")));
        name.setMaxLength(64);
        name.setHint(Component.literal("Inventory name"));
        var save = add("Save current", left+panelWidth-90, top+24, 90, () -> {
            if (store.unavailable() || minecraft.player == null) return;
            String entered = name.getValue().trim();
            if (entered.isEmpty()) { feedback = "Enter a name."; return; }
            if (p.layouts.size() >= 100) { feedback = "Maximum 100 layouts."; return; }
            if (p.layouts.stream().anyMatch(l -> l.name().equalsIgnoreCase(entered))) {
                feedback = "A layout with that name already exists."; return;
            }
            p.layouts.add(new InventoryPreferences.Layout(entered, InventoryView.remember(minecraft.player), true));
            selected=p.layouts.size()-1; page=selected/rowCount;
            changed();
        });
        save.active = !store.unavailable();
        if (saveFirst && p.layouts.isEmpty()) setInitialFocus(name);
        int start=page*rowCount, end=Math.min(start+rowCount,p.layouts.size());
        for (int i=start;i<end;i++) {
            int index=i, y=top+51+(i-start)*22;
            var layout=p.layouts.get(i);
            String display=(i+1)+". "+layout.name()+(layout.enabled()?"":" (off)");
            var row=add(display,left,y,panelWidth-90,()->{selected=index;rebuildWidgets();});
            row.active=index!=selected;
            add(layout.enabled()?"On":"Off",left+panelWidth-88,y,42,()->{
                p.layouts.set(index,new InventoryPreferences.Layout(layout.name(),layout.slots(),!layout.enabled()));changed();
            });
            var up=add("↑",left+panelWidth-44,y,21,()->{
                if(index>0){Collections.swap(p.layouts,index,index-1);selected=index-1;page=selected/rowCount;changed();}
            });up.active=index>0;
            var down=add("↓",left+panelWidth-22,y,22,()->{
                if(index+1<p.layouts.size()){Collections.swap(p.layouts,index,index+1);selected=index+1;page=selected/rowCount;changed();}
            });down.active=index+1<p.layouts.size();
        }
        int controlsY=top+53+rowCount*22;
        add("‹",left,controlsY,24,()->{if(page>0){page--;rebuildWidgets();}}).active=page>0;
        add("›",left+26,controlsY,24,()->{if((page+1)*rowCount<p.layouts.size()){page++;rebuildWidgets();}}).active=(page+1)*rowCount<p.layouts.size();
        var remove=add("Remove selected",left+52,controlsY,110,()->{
            if(selected<p.layouts.size()){p.layouts.remove(selected);changed();}
        });remove.active=!p.layouts.isEmpty()&&!store.unavailable();
        add("Preview",left+164,controlsY,Math.max(45,panelWidth-164),()->{controller.preview(selected);onClose();});
        if(store.hasContext()) add(store.usingScope()?"Current world/server":"Global",left+panelWidth-118,top,118,()->{store.setScope(!store.usingScope());controller.preview(-1);sorter.reset();selected=page=0;rebuildWidgets();});
        int settingY=height-67;
        int third=(panelWidth-4)/3;
        add(p.enabled ? "Sorting: On" : "Sorting: Off",left,settingY,third,()->{
            p.enabled=!p.enabled;sorter.reset();changed();
        }).active=!store.unavailable();
        add(switch(p.mode){case AUTO -> "Instant (auto)";case INSTANT -> "Instant";case DELAYED -> "Delayed";},
                left+third+2,settingY,third,()->{p.mode=InventoryPreferences.Mode.values()[(p.mode.ordinal()+1)%3];sorter.reset();changed();});
        add(p.ghosts?"Ghosts: On":"Ghosts: Off",left+2*third+4,settingY,panelWidth-2*third-4,()->{p.ghosts=!p.ghosts;changed();});
        add("−",left,settingY+22,20,()->{p.delayTicks=Math.max(2,p.delayTicks-1);changed();});
        add(p.delayTicks+" ticks",left+22,settingY+22,62,()->{}).active=false;
        add("+",left+86,settingY+22,20,()->{p.delayTicks=Math.min(40,p.delayTicks+1);changed();});
        add("Preferred rules",left+108,settingY+22,Math.max(70,panelWidth-156),
                ()->minecraft.gui.setScreen(new RulesScreen(this,store,sorter)));
        add("Back",left+panelWidth-46,settingY+22,46,this::onClose);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta) {
        super.extractRenderState(g,mouseX,mouseY,delta);
        g.centeredText(font,title,width/2,top+5,0xFFFFFFFF);
        String line=store.unavailable()?"Config unreadable; sorting paused.":sorter.paused()?"Sorting paused after a rejected change.":sorter.fallback()?"Delayed fallback active.":feedback;
        g.centeredText(font,line,width/2,height-17,0xFFD7D7D7);
        var layouts=store.get().layouts;
        int y=top+76+rowCount*22;
        if(selected>=0&&selected<layouts.size()&&y+18<height-67){
            var l=layouts.get(selected);
            int start=(width-9*18)/2;
            for(int slot=0;slot<9;slot++){
                g.fill(start+slot*18,y,start+slot*18+17,y+17,0xFF565656);
                Ghosts.draw(g,l.slots().get(slot),start+slot*18,y,false);
            }
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
