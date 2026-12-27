package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Additional controls share the existing inventory screen; no modal screen navigation. */
final class InventoryExtras {
    private enum Page { LAYOUTS, RULES, SETTINGS }
    private static final Map<Screen,InventoryExtras> INSTANCES=new WeakHashMap<>();
    private final Minecraft client;
    private final Screen screen;
    private final RemembertoriesClient controller;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private final List<AbstractWidget> widgets=new ArrayList<>();
    private final List<int[]> positions=new ArrayList<>();
    private Page page=Page.LAYOUTS;
    private boolean opened, visible;
    private int layoutIndex, ruleIndex, x,y,w,h;
    private String confirm="", message="";
    private EditBox item,trigger,name;
    private InventoryExtras(Minecraft client,Screen screen,RemembertoriesClient controller,PreferenceStore store,BackgroundSorter sorter){
        this.client=client;this.screen=screen;this.controller=controller;this.store=store;this.sorter=sorter;
    }
    static void attach(Minecraft client,Screen screen,RemembertoriesClient controller,PreferenceStore store,BackgroundSorter sorter){
        INSTANCES.put(screen,new InventoryExtras(client,screen,controller,store,sorter));
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(screen).register(INSTANCES::remove);
        var left=new InventoryExtras(client,screen,controller,store,sorter);
        left.page=DisplaySettings.inventory()?Page.SETTINGS:Page.RULES;left.opened=true;
        PersistentSettings.attach(screen,left);left.rebuild();
        var right=INSTANCES.get(screen);right.page=Page.LAYOUTS;right.opened=true;right.layoutIndex=Math.max(0,KitSelection.current(store));SelectedTabState.set(screen,0);right.rebuild();
    }
    static void toggle(Minecraft client,Screen screen,RemembertoriesClient controller,PreferenceStore store,BackgroundSorter sorter){
        var e=INSTANCES.get(screen);if(e==null)return;
        Page target=Page.values()[TopTabs.take(screen)];
        if(target==Page.SETTINGS)return;
        if(e.opened&&e.page==target)return;
        e.page=target;SelectedTabState.set(screen,target.ordinal());e.opened=true;e.confirm="";e.message="";e.rebuild();
    }
    static void refresh(Screen screen,boolean controlsVisible){
        var e=INSTANCES.get(screen);if(e==null)return;
        e.visible=e.opened&&controlsVisible;
        for(var b:e.widgets)b.visible=e.visible;
        if(e.visible)e.place();
        var left=PersistentSettings.get(screen);
        if(left!=null){
            Page target=DisplaySettings.inventory()?Page.SETTINGS:Page.RULES;
            if(left.page!=target){left.page=target;left.rebuild();}
            if(!DisplaySettings.inventory()&&e.page!=Page.LAYOUTS){e.page=Page.LAYOUTS;e.opened=true;e.rebuild();}
            left.visible=controlsVisible;
            for(var b:left.widgets)b.visible=controlsVisible;
            if(left.visible)left.place();
        }
    }
    static void contentsChanged(Screen screen){
        var right=INSTANCES.get(screen);if(right!=null&&right.opened)right.rebuild();
        var left=PersistentSettings.get(screen);if(left!=null&&left.opened&&left.page==Page.RULES)left.rebuild();
    }
    static void profileSaved(Screen screen,int index){
        var right=INSTANCES.get(screen);
        if(right!=null){right.layoutIndex=index;right.page=Page.LAYOUTS;right.opened=true;right.message="Saved";SelectedTabState.set(screen,0);right.rebuild();}
        var left=PersistentSettings.get(screen);if(left!=null&&left.opened&&left.page==Page.RULES)left.rebuild();
    }
    static void draw(Screen screen,GuiGraphicsExtractor graphics){
        var e=INSTANCES.get(screen);if(e!=null&&e.visible)e.render(graphics);
        var left=PersistentSettings.get(screen);if(left!=null&&left.visible)left.render(graphics);
    }
    private void geometry(){
        var g=(ContainerScreenAccessor)screen;
        int left=g.remembertoriesLeft(), right=left+g.remembertoriesWidth();
        int leftRoom=Math.max(0,left-10),rightRoom=Math.max(0,screen.width-right-10);
        boolean rightSide=PersistentSettings.get(screen)!=this;
        w=Math.min(180,Math.max(62,rightSide?rightRoom:leftRoom));
        x=rightSide?right+5:Math.max(2,left-w-5);
        y=Math.max(4,g.remembertoriesTop()+(rightSide&&DisplaySettings.inventory()?24:0));
        h=Math.min(196,screen.height-y-3);
    }
    private void place(){
        geometry();
        int maxRow=20;for(int[] pos:positions)if(pos[1]>=0)maxRow=Math.max(maxRow,pos[1]+20-(page==Page.SETTINGS?26:0));
        double scale=Math.min(1.0,Math.max(.55,(screen.height-y-15)/(double)maxRow));
        for(int i=0;i<widgets.size();i++){
            var b=widgets.get(i);var p=positions.get(i);
            if(p[1]==-100){
                var geo=(ContainerScreenAccessor)screen;
                int right=geo.remembertoriesLeft()+geo.remembertoriesWidth();
                int gearX=Math.min(screen.width-20,right+4);
                int start=gearX+22, available=screen.width-start-2, tabY=geo.remembertoriesTop();
                if(available<57){start=Math.max(2,screen.width-110);available=screen.width-start-2;tabY+=22;}
                int tabWidth=Math.max(18,Math.min(55,(available-4)/3));
                b.setRectangle(tabWidth,20,start+p[0]*(tabWidth+2),Math.max(0,tabY));b.visible=visible;continue;
            }
            int inner=w-8, bx=x+4+p[0]*inner/100, bw=Math.max(16,p[2]*inner/100-2);
            if(b instanceof Button && b.getMessage().getString().length()==1 && "‹›↑↓✓×−+".contains(b.getMessage().getString())){
                bx+=Math.max(0,(bw-20)/2);bw=20;
            }
            int row=page==Page.SETTINGS?p[1]-26:p[1];
            b.setRectangle(bw,Math.max(13,(int)Math.floor(20*scale)),bx,y+Math.max(0,(int)(row*scale)));b.visible=visible;
        }
    }
    private void addWidget(AbstractWidget b,int col,int row,int width,int height){
        widgets.add(b);positions.add(new int[]{col,row,width,height});Screens.getWidgets(screen).add(b);
    }
    private Button button(String label,int col,int row,int width,Runnable action){
        var b=Button.builder(Component.literal(label),v->action.run()).bounds(0,0,20,20).build();
        addWidget(b,col,row,width,18);UiTips.settings(b,label);return b;
    }
    private EditBox edit(String value,String hint,int col,int row,int width){
        var e=new EditBox(client.font,0,0,100,18,Component.literal(hint));
        e.setMaxLength(128);e.setValue(value);e.setHint(Component.literal(hint));addWidget(e,col,row,width,18);return e;
    }
    private void changed(){
        message=store.save()?"Saved":"Save failed";sorter.invalidate();confirm="";rebuild();
    }
    private boolean authorize(String key,String prompt){
        if(confirm.equals(key)){confirm="";return true;}
        confirm=key;message=prompt;return false;
    }
    private void rebuild(){
        screen.clearFocus();Screens.getWidgets(screen).removeAll(widgets);widgets.clear();positions.clear();
        if(!opened){visible=false;return;}
        visible=true;
        InventoryTabs.add(screen,widgets,positions,page.ordinal(),()->{
            page=Page.values()[(page.ordinal()+1)%3];confirm="";message="";rebuild();
        });
        if(PersistentSettings.get(screen)!=this)InventoryTabClose.set(screen,()->{opened=false;rebuild();});
        switch(page){case LAYOUTS->layouts();case RULES->rules();case SETTINGS->settings();}
        place();
    }
    private void layouts(){
        var p=store.get();
        var scopeButton=button(store.scopeLabel(),0,0,100,()->{
            store.setScope(!store.usingScope());KitSelection.scope(store.scopeKey());
            controller.preview(-1);sorter.reset();layoutIndex=Math.max(0,KitSelection.current(store));
            confirm="";message="";rebuild();var left=PersistentSettings.get(screen);if(left!=null)left.rebuild();
        });UiTips.set(scopeButton,"Switch between global saves and saves for this world or server.");scopeButton.active=store.hasContext();
        UiTips.set(button("New Profile",0,22,100,()->InventoryControls.newProfile(screen)),"Save the current inventory as a new named profile.");
        if(p.layouts.isEmpty())return;
        layoutIndex=Math.clamp(layoutIndex,0,p.layouts.size()-1);
        int idx=layoutIndex;var l=p.layouts.get(idx);
        button("‹",0,44,22,()->{if(layoutIndex>0)layoutIndex--;controller.preview(layoutIndex);rebuild();}).active=idx>0;
        button("Priority "+(idx+1),22,154,56,()->{}).active=false;
        button("›",78,44,22,()->{if(layoutIndex+1<p.layouts.size())layoutIndex++;controller.preview(layoutIndex);rebuild();}).active=idx+1<p.layouts.size();
        name=edit(l.name(),"Profile name",22,44,56);name.setMaxLength(64);
        UiTips.set(button("Save Profile",0,110,100,()->InventoryControls.beginSave(screen,idx,name.getValue())),"Update this profile with the current inventory and edited name.");
        button(l.enabled()?"Sort ON":"Sort OFF",0,88,100,()->{p.layouts.set(idx,new InventoryPreferences.Layout(l.name(),l.slots(),!l.enabled()));changed();});
        button("↑",0,154,22,()->{if(idx>0){Collections.swap(p.layouts,idx,idx-1);layoutIndex--;controller.preview(layoutIndex);changed();}}).active=idx>0;
        button("↓",78,154,22,()->{if(idx+1<p.layouts.size()){Collections.swap(p.layouts,idx,idx+1);layoutIndex++;controller.preview(layoutIndex);changed();}}).active=idx+1<p.layouts.size();
        button(PreviewMode.active(controller)?"Stop":"Preview",0,66,50,()->{PreviewMode.toggle(controller,idx);rebuild();});
        button("Delete",0,132,100,()->{
            if(!authorize("remove-layout","Click Delete again"))return;
            DropPreferences.setLayout(client,store,l.name(),false);p.layouts.remove(idx);controller.preview(-1);changed();
        });
        button(DropPreferences.layout(client,store,l.name())?"Drop ON":"Drop OFF",50,66,50,()->{
            boolean on=DropPreferences.layout(client,store,l.name());
            message=DropPreferences.setLayout(client,store,l.name(),!on)?"Saved":"Save failed";sorter.invalidate();rebuild();
        });
        KitControls.add(screen,widgets,positions,store,sorter,l.name(),176);
    }
    private void rules(){
        var p=store.get();
        if(p.rules.isEmpty()){
            UiTips.set(button("Add rule",0,26,100,()->InventoryControls.beginPreference(screen)),"Select a destination slot and one or more preferred items.");
            return;
        }
        ruleIndex=Math.clamp(ruleIndex,0,p.rules.size()-1);
        int idx=ruleIndex;var r=p.rules.get(idx);
        button("‹",0,0,22,()->{ruleIndex--;rebuild();}).active=idx>0;
        button("Rule "+(idx+1)+" / "+p.rules.size(),22,0,56,()->{}).active=false;
        button("›",78,0,22,()->{ruleIndex++;rebuild();}).active=idx+1<p.rules.size();
        item=edit(r.item().id(),"Preferred item ID",0,22,74);
        UiTips.set(button("✓",74,22,26,()->{
            var spec=InventoryView.spec(client.player,Ghosts.resolve(item.getValue().trim()));
            if(spec.empty()){message="Unknown item";return;}
            p.rules.set(idx,new InventoryPreferences.Rule(spec,r.condition(),r.trigger(),r.slots()));changed();
        }),"Save the preferred item.");
        button(switch(r.condition()){case ALWAYS->"Always";case PRESENT->"If present";case ABSENT->"If absent";},0,44,50,()->{
            var condition=InventoryPreferences.Condition.values()[(r.condition().ordinal()+1)%3];
            String id=trigger.getValue().trim();
            if(condition!=InventoryPreferences.Condition.ALWAYS&&Ghosts.resolve(id).isEmpty()){message="Enter condition item";trigger.setFocused(true);return;}
            p.rules.set(idx,new InventoryPreferences.Rule(r.item(),condition,condition==InventoryPreferences.Condition.ALWAYS?"":id,r.slots()));changed();
        });
        button("Use held",50,44,50,()->{
            var spec=InventoryView.spec(client.player,client.player.getMainHandItem());if(spec.empty())return;
            p.rules.set(idx,new InventoryPreferences.Rule(spec,r.condition(),r.trigger(),r.slots()));changed();
        });
        trigger=edit(r.trigger(),"Condition item ID",0,66,74);
        UiTips.set(button("✓",74,66,26,()->{
            var id=trigger.getValue().trim();if(Ghosts.resolve(id).isEmpty()){message="Unknown item";return;}
            var condition=r.condition()==InventoryPreferences.Condition.ALWAYS?InventoryPreferences.Condition.PRESENT:r.condition();
            p.rules.set(idx,new InventoryPreferences.Rule(r.item(),condition,id,r.slots()));changed();
        }),"Save the condition item.");
        UiTips.set(button("Add rule",0,88,50,()->InventoryControls.beginPreference(screen)),"Select a destination slot and preferred items.");
        UiTips.set(button("Delete",50,88,50,()->{p.rules.remove(idx);changed();}),"Delete this preferred-item rule.");
        button("↑",0,110,22,()->{Collections.swap(p.rules,idx,idx-1);ruleIndex--;changed();}).active=idx>0;
        button("Priority "+(idx+1),22,110,56,()->{}).active=false;
        button("↓",78,110,22,()->{Collections.swap(p.rules,idx,idx+1);ruleIndex++;changed();}).active=idx+1<p.rules.size();
    }
    private void settings(){
        var p=store.get();
        button(p.enabled?"Background: ON":"Background: OFF",0,26,100,()->{p.enabled=!p.enabled;sorter.reset();changed();});
        button(switch(p.mode){case AUTO->"Auto (instant)";case INSTANT->"Instant";case DELAYED->"Delayed";},0,48,100,()->{
            p.mode=InventoryPreferences.Mode.values()[(p.mode.ordinal()+1)%3];sorter.reset();changed();
        });
        var delay=new DelayRangeFields(client.font,p);
        addWidget(delay.min,0,70,50,20);addWidget(delay.max,50,70,50,20);
        UiTips.set(button("Apply delay range",0,92,100,()->{
            if(!delay.apply(p)){message="Use 2–40 ticks, min ≤ max";return;}
            sorter.reset();changed();
        }),"Set minimum and maximum sorting delay in ticks. Equal values use a fixed delay.");
        UiTips.set(button(p.visibleSort?"Visible sort: ON":"Visible sort: OFF",0,114,100,()->{p.visibleSort=!p.visibleSort;sorter.reset();changed();}),"Open inventory, move the cursor between slots, swap without dropping, and close when done.");
        button(p.ghosts?"Ghosts: ON":"Ghosts: OFF",0,136,100,()->{p.ghosts=!p.ghosts;changed();});
        button("Global drop: "+(DropPreferences.global()?"ON":"OFF"),0,158,100,()->{
            boolean on=DropPreferences.global();
            message=DropPreferences.setGlobal(!on)?"Saved":"Save failed";sorter.invalidate();rebuild();
        });
        Boolean local=DropPreferences.local(client);
        button("World drop: "+(local==null?"inherit":local?"ON":"OFF"),0,180,100,()->{
            Boolean next=local==null?Boolean.TRUE:local?Boolean.FALSE:null;
            message=DropPreferences.setLocal(client,next)?"Saved":"Save failed";sorter.invalidate();rebuild();
        }).active=store.hasContext();
        SlotPreferenceDisplay.setting(screen,widgets,positions);positions.getLast()[1]=202;
        TypeChoiceControls.setting(screen,widgets,positions,sorter);positions.getLast()[1]=224;
    }
    private void render(GuiGraphicsExtractor g){
        // The surrounding inventory stays interactive; the panel occupies only free side space.
        var p=store.get();
        if(page==Page.LAYOUTS){
            if(p.layouts.isEmpty()){
                g.centeredText(client.font,"No saved profiles",x+w/2,y+47,0xFFFFFFFF);
            }
        }else if(page==Page.RULES&&p.rules.isEmpty()){
            g.centeredText(client.font,"No preferred rules",x+w/2,y+3,0xFFFFFFFF);
        }
        if(!message.isEmpty()){
            int bottom=y;
            for(var widget:widgets)if(widget.visible)bottom=Math.max(bottom,widget.getY()+widget.getHeight());
            int mx=Math.clamp(x+(w-client.font.width(message))/2,2,Math.max(2,screen.width-client.font.width(message)-2));
            g.text(client.font,message,mx,Math.min(screen.height-11,bottom+5),0xFFFFDD90,true);
        }
    }
}
