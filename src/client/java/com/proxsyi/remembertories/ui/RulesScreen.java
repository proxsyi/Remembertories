package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class RulesScreen extends Screen {
    private final Screen parent;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private final LinkedHashSet<Integer> slots=new LinkedHashSet<>();
    private InventoryPreferences.Condition condition=InventoryPreferences.Condition.ALWAYS;
    private EditBox item, trigger;
    private String itemText="", triggerText="", feedback="";
    private int left, panelWidth, ruleIndex=0;
    private boolean lockMode;

    public RulesScreen(Screen parent,PreferenceStore store,BackgroundSorter sorter){
        super(Component.literal("Preferred slots"));
        this.parent=parent;this.store=store;this.sorter=sorter;
    }
    private Button add(String label,int x,int y,int w,Runnable action){
        return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,w,20).build());
    }
    private void change(){
        feedback=store.save()?"Saved":"Could not write settings";
        sorter.invalidate();
        rebuildWidgets();
    }
    @Override protected void init(){
        var p=store.get();
        panelWidth=Math.min(320,width-12);left=(width-panelWidth)/2;
        int half=(panelWidth-4)/2;
        item=addRenderableWidget(new EditBox(font,left,24,half,20,Component.literal("Preferred item registry ID")));
        item.setMaxLength(128);item.setValue(itemText);item.setHint(Component.literal("Item ID"));
        item.setResponder(v->itemText=v);
        trigger=addRenderableWidget(new EditBox(font,left+half+4,24,half,20,Component.literal("Condition item registry ID")));
        trigger.setMaxLength(128);trigger.setValue(triggerText);trigger.setHint(Component.literal("Condition item ID"));
        trigger.setResponder(v->triggerText=v);trigger.active=condition!=InventoryPreferences.Condition.ALWAYS;
        add("Use held item",left,47,half,()->{
            if(minecraft.player!=null){
                itemText=InventoryView.spec(minecraft.player,minecraft.player.getMainHandItem()).id();
                rebuildWidgets();
            }
        });
        add(conditionLabel(),left+half+4,47,half,()->{
            condition=InventoryPreferences.Condition.values()[(condition.ordinal()+1)%3];rebuildWidgets();
        });
        int gap=Math.min(24,(panelWidth-8)/9),x=(width-gap*9)/2;
        int gridY=78;
        for(int row=0;row<4;row++){
            for(int col=0;col<9;col++){
                int s=row==3?col:9+row*9+col;
                String label=lockMode?(p.lockedSlots.contains(s)?"L":"·"):(slots.contains(s)?String.valueOf(new ArrayList<>(slots).indexOf(s)+1):"·");
                var button=add(label,x+col*gap,gridY+row*21,gap-2,()->{
                    if(lockMode){
                        if(!p.lockedSlots.remove(s))p.lockedSlots.add(s);change();
                    }else{
                        if(!slots.remove(s))slots.add(s);rebuildWidgets();
                    }
                });
                button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    (s<9?"Hotbar ":"Inventory ")+(s<9?s+1:s-8))));
            }
        }
        int y=gridY+85;
        add(lockMode?(p.lockedSlots.contains(InventoryPreferences.OFFHAND)?"Offhand L":"Offhand"):
            (slots.contains(InventoryPreferences.OFFHAND)?"Offhand "+(new ArrayList<>(slots).indexOf(InventoryPreferences.OFFHAND)+1):"Offhand"),
            left,y,70,()->{
                int off=InventoryPreferences.OFFHAND;
                if(lockMode){if(!p.lockedSlots.remove(off))p.lockedSlots.add(off);change();}
                else {if(!slots.remove(off))slots.add(off);rebuildWidgets();}
            });
        y+=22;
        add(lockMode?"Lock slots: On":"Lock slots: Off",left,y,half,()->{lockMode=!lockMode;rebuildWidgets();});
        add("Add rule",left+half+4,y,half,()->{
            if(store.unavailable()||minecraft.player==null)return;
            if(slots.isEmpty()||itemText.isBlank()){feedback="Select an item and preferred slots.";return;}
            var held=minecraft.player.getMainHandItem();
            var spec=InventoryView.spec(minecraft.player,held);
            if(!spec.id().equals(itemText.trim())) spec=InventoryView.spec(minecraft.player,Ghosts.resolve(itemText.trim()));
            if(spec.empty()||condition!=InventoryPreferences.Condition.ALWAYS&&Ghosts.resolve(triggerText.trim()).isEmpty()){
                feedback="Enter valid registered item IDs.";return;
            }
            if(p.rules.size()>=100){feedback="Maximum 100 rules.";return;}
            p.rules.add(new InventoryPreferences.Rule(spec,condition,condition==InventoryPreferences.Condition.ALWAYS?"":triggerText.trim(),List.copyOf(slots)));
            slots.clear();ruleIndex=p.rules.size()-1;change();
        }).active=!lockMode&&!store.unavailable();

        if(!p.rules.isEmpty()){
            ruleIndex=Math.clamp(ruleIndex,0,p.rules.size()-1);
            int idx=ruleIndex;
            int buttonY=height-43;
            add("‹",left,buttonY,24,()->{if(ruleIndex>0){ruleIndex--;rebuildWidgets();}}).active=ruleIndex>0;
            add("›",left+26,buttonY,24,()->{if(ruleIndex+1<p.rules.size()){ruleIndex++;rebuildWidgets();}}).active=ruleIndex+1<p.rules.size();
            add("↑",left+52,buttonY,24,()->{if(idx>0){Collections.swap(p.rules,idx,idx-1);ruleIndex--;change();}}).active=idx>0;
            add("↓",left+78,buttonY,24,()->{if(idx+1<p.rules.size()){Collections.swap(p.rules,idx,idx+1);ruleIndex++;change();}}).active=idx+1<p.rules.size();
            add("Remove",left+104,buttonY,70,()->{p.rules.remove(idx);change();});
        }
        add("Back",left+panelWidth-48,height-43,48,this::onClose);
    }
    private String conditionLabel(){return switch(condition){case ALWAYS->"Always";case PRESENT->"When item present";case ABSENT->"When item absent";};}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);
        g.centeredText(font,title,width/2,7,0xFFFFFFFF);
        g.centeredText(font,lockMode?"Choose slots to protect":"Click slots in preference order",width/2,69,0xFFD7D7D7);
        var rules=store.get().rules;
        if(!rules.isEmpty()&&ruleIndex<rules.size()){
            var r=rules.get(ruleIndex);
            String text=(ruleIndex+1)+"/"+rules.size()+" · "+r.item().id()+" · "+r.condition().name().toLowerCase(Locale.ROOT)+(r.trigger().isEmpty()?"":" "+r.trigger());
            g.centeredText(font,text,width/2,height-55,0xFFE0E0E0);
        }
        g.centeredText(font,feedback,width/2,height-15,0xFFE0E0E0);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
