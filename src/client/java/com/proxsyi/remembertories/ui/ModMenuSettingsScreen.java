package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ModMenuSettingsScreen extends Screen {
    private enum Tab { SORTING, DISPLAY, PROFILES }
    private final Screen parent;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private Tab tab=Tab.SORTING;
    private String message="";
    public ModMenuSettingsScreen(Screen parent,PreferenceStore store,BackgroundSorter sorter){
        super(Component.literal("Remembertories"));this.parent=parent;this.store=store;this.sorter=sorter;
    }
    private int panelWidth(){return Math.max(90,Math.min(306,width-20));}
    private int left(){return (width-panelWidth())/2;}
    private int top(){return Math.max(24,height/2-(tab==Tab.SORTING?94:58));}
    private Button button(String label,String tooltip,int x,int y,int w,Runnable action){
        var b=addRenderableWidget(Button.builder(Component.literal(label),v->action.run()).bounds(x,y,w,20).build());
        UiTips.set(b,tooltip);return b;
    }
    private Button add(String label,String tooltip,int row,int col,Runnable action){
        int w=(panelWidth()-6)/2;
        return button(label,tooltip,left()+col*(w+6),top()+27+row*24,w,action);
    }
    private void refreshConfig(){message=store.save()?"Saved":"Could not save";sorter.reset();rebuildWidgets();}
    @Override protected void init(){
        if(store==null||sorter==null){button("Back","Return to Mod Menu.",left(),top()+80,panelWidth(),this::onClose);return;}
        String[] titles={"Sorting","Display","Profiles & Drop"};
        String[] tips={"Sorting speed and matching behavior.","Inventory controls and item overlays.","Global or world/server profiles and automatic item dropping."};
        int tw=(panelWidth()-8)/3;
        for(int i=0;i<titles.length;i++){
            Tab selected=Tab.values()[i];
            button(titles[i],tips[i],left()+i*(tw+4),top(),tw,()->{tab=selected;message="";rebuildWidgets();}).active=tab!=selected;
        }
        var p=store.get();
        switch(tab){
            case SORTING->{
                add(p.enabled?"Background: ON":"Background: OFF","Toggle background sorting. The Sort Now key still works when background sorting is off.",0,0,()->{p.enabled=!p.enabled;refreshConfig();});
                add(switch(p.mode){case AUTO->"Auto (instant)";case INSTANT->"Instant";case DELAYED->"Delayed";},"Choose instant sorting, delayed sorting, or automatic fallback.",0,1,()->{
                    p.mode=InventoryPreferences.Mode.values()[(p.mode.ordinal()+1)%3];refreshConfig();
                });
                add("Type sorting: "+(TypeSort.enabled()?"ON":"OFF"),"Match compatible armor, weapons, tools and food when exact saved items are unavailable.",1,0,()->{TypeSort.setEnabled(!TypeSort.enabled());sorter.reset();rebuildWidgets();});
                add(p.visibleSort?"Visible sort: ON":"Visible sort: OFF","Open inventory, move the cursor between slots, swap without dropping, and close when done. Manual actions interrupt sorting.",1,1,()->{p.visibleSort=!p.visibleSort;refreshConfig();});
                var combat=new CombatModeAction();
                combat.bind(add(CombatModeAction.label(),
                    "After attacking another player with a weapon, pause sorting for 10 seconds. No survival excludes Survival mode; incoming damage never triggers this.",
                    2,0,combat));
                var fields=new DelayRangeFields[1];
                var delay=new DelayRangeFields(font,p,()->{
                    if(fields[0]==null)return;
                    int prevMin=p.delayMinMs(),prevMax=p.delayMaxMs();
                    if(!fields[0].apply(p)){message="Enter valid min/max (0–10,000 ms).";return;}
                    if(p.delayMinMs()==prevMin&&p.delayMaxMs()==prevMax){message="";return;}
                    if(store.save()){message="Saved";sorter.reset();}
                    else {p.setDelayRange(prevMin,prevMax);message="Could not save delay";}
                });
                fields[0]=delay;
                int w=(panelWidth()-6)/2;
                delay.min.setRectangle(w,20,left(),top()+108);
                delay.max.setRectangle(w,20,left()+w+6,top()+108);
                addRenderableWidget(delay.min);addRenderableWidget(delay.max);
            }
            case DISPLAY->{
                add(p.ghosts?"Ghosts: ON":"Ghosts: OFF","Show remembered items faintly behind the real inventory items.",0,0,()->{p.ghosts=!p.ghosts;refreshConfig();});
                add("Hover hints: "+(HoverSettings.enabled()?"ON":"OFF"),"Show enlarged preferred-item icons when hovering a preferred slot.",0,1,()->{HoverSettings.toggle();rebuildWidgets();});
            }
            case PROFILES->{
                add("Kit: "+(KitSelection.auto()?"Auto":KitSelection.selectedName()),"Return to automatic matching of the closest saved inventory.",0,0,()->{KitSelection.selectAuto();sorter.reset();rebuildWidgets();});
                add(store.scopeLabel(),"Local saves belong to this world or server. Global saves work everywhere.",0,1,()->{if(!store.setScope(!store.usingScope())){message="Could not switch scope";return;}KitSelection.scope(store.scopeKey());sorter.reset();rebuildWidgets();}).active=store.hasContext();
                add("Global drop: "+(DropPreferences.global()?"ON":"OFF"),"Opt in to automatically dropping items outside enabled saved inventories globally.",1,0,()->{
                    message=DropPreferences.setGlobal(!DropPreferences.global())?"Saved":"Could not save";sorter.reset();rebuildWidgets();
                });
                Boolean local=DropPreferences.local(Minecraft.getInstance());
                add("World drop: "+(local==null?"inherit":local?"ON":"OFF"),"Override global auto-drop for this world or server, or inherit the global setting.",1,1,()->{
                    Boolean next=local==null?Boolean.TRUE:local?Boolean.FALSE:null;
                    message=DropPreferences.setLocal(Minecraft.getInstance(),next)?"Saved":"Could not save";sorter.reset();rebuildWidgets();
                }).active=store.hasContext();
            }
        }
        button("Done","Return to the previous screen.",left(),top()+(tab==Tab.SORTING?132:86),panelWidth(),this::onClose);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);g.centeredText(font,title,width/2,Math.max(6,top()-17),0xFFFFFFFF);
        if(tab==Tab.SORTING&&store!=null&&sorter!=null){
            int w=(panelWidth()-6)/2;
            g.centeredText(font,"Minimum delay (ms)",left()+w/2,top()+97,0xFFDADADA);
            g.centeredText(font,"Maximum delay (ms)",left()+w+6+w/2,top()+97,0xFFDADADA);
        }
        if(!message.isEmpty())g.centeredText(font,message,width/2,Math.min(height-12,top()+(tab==Tab.SORTING?156:112)),0xFFE7D09B);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
