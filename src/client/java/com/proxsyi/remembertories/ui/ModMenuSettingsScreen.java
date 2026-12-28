package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import com.proxsyi.remembertories.sort.SortingContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ModMenuSettingsScreen extends Screen {
    private enum Tab { SORTING, DISPLAY, PROFILES, RECOVERY }
    private final Screen parent;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private Tab tab=Tab.SORTING;
    private String message="";
    public ModMenuSettingsScreen(Screen parent,PreferenceStore store,BackgroundSorter sorter){
        super(Component.literal("Remembertories"));this.parent=parent;this.store=store;this.sorter=sorter;
    }
    private int panelWidth(){return Math.max(90,Math.min(360,width-20));}
    private int left(){return (width-panelWidth())/2;}
    private int top(){return Math.max(24,height/2-94);}
    private Button button(String label,String tooltip,int x,int y,int w,Runnable action){
        var b=addRenderableWidget(Button.builder(Component.literal(label),v->action.run()).bounds(x,y,w,20).build());
        UiTips.set(b,tooltip);return b;
    }
    private Button add(String label,String tooltip,int row,int col,Runnable action){
        int w=(panelWidth()-6)/2;
        return button(label,tooltip,left()+col*(w+6),top()+27+row*24,w,action);
    }
    private void refreshConfig(){message=store.save()?"":"Could not save";sorter.reset();rebuildWidgets();}
    @Override protected void init(){
        if(store==null||sorter==null){button("Back","Return to Mod Menu.",left(),top()+80,panelWidth(),this::onClose);return;}
        String[] titles={"Sorting","Display","Auto-Drop","Recovery"};
        String[] tips={"Sorting and matching.","Inventory item overlays.","Automatic dropping settings.","Death inventory recovery."};
        int tw=(panelWidth()-16)/5;
        boolean anti=AntiCheatTab.active(this);
        for(int i=0;i<titles.length;i++){
            Tab selected=Tab.values()[i];
            button(titles[i],tips[i],left()+i*(tw+4),top(),tw,()->{AntiCheatTab.clear(this);tab=selected;message="";rebuildWidgets();}).active=anti||tab!=selected;
        }
        button("Anti-Cheat","PvP and offhand safeguards.",left()+4*(tw+4),top(),tw,new AntiCheatTab(this)).active=!anti;
        var p=store.get();
        if(anti){
                var combat=new CombatModeAction();
                var combatButton=add(CombatModeAction.label(),"",0,0,combat);
                combat.bind(combatButton);
                SafetyTooltip.set(combatButton,"ON: Hitting a player with a weapon enters combat for 7 seconds.\nSorting pauses until the combat timer ends.\nOFF: Allow sorting during PvP.");
                var totem=new AutoTotemAction(sorter::reset);
                var totemButton=add(AutoTotemAction.label(),"",0,1,totem);
                totem.bind(totemButton);
                SafetyTooltip.set(totemButton,"ON: Prevent automatic Totem of Undying placement in Offhand.\nOFF: Allow automatic placement in Offhand.\n? Manual Sorting is unaffected regardless of this setting.");
                var displayAction=new CombatDisplayAction();
                var display=add(CombatDisplayAction.label(),"",1,0,displayAction);
                displayAction.bind(combatButton,display);
        }else switch(tab){
            case SORTING->{
                var background=add(p.enabled?"Auto Sort: ON":"Auto Sort: OFF","",0,0,()->{p.enabled=!p.enabled;refreshConfig();});
                SafetyTooltip.set(background,"ON: Sort automatically when items are picked up or used.\nOFF: Sort only when using your manual sorting key.");
                var speed=add(switch(p.mode){case AUTO->"Speed: Auto";case INSTANT->"Speed: Instant";case DELAYED->"Speed: Delayed";},"",0,1,()->{
                    p.mode=InventoryPreferences.Mode.values()[(p.mode.ordinal()+1)%3];refreshConfig();
                });
                SafetyTooltip.set(speed,"Auto: Use delay in Multiplayer and sort instantly in Singleplayer.\nInstant: Sort without an added delay.\nDelayed: Use the configured delay range.");
                add("Type Sorting: "+(TypeSort.enabled()?"ON":"OFF"),"ON: Find compatible armor, weapons, tools, and food.\nOFF: Match the specific saved item.",1,0,()->{TypeSort.setEnabled(!TypeSort.enabled());sorter.reset();rebuildWidgets();});
                var visible=add(VisibleModeSettings.label(p),"",1,1,()->{if(VisibleModeSettings.cycle(p))refreshConfig();else{message="Could not save";rebuildWidgets();}});
                SafetyTooltip.set(visible,"Locked Cursor: Opens Inventory and controls your mouse.\nMouse Cancel: Opens Inventory but stops if you move your mouse.\nBackground Sort: Sorts without opening Inventory.\n? Press your manual sorting key again or close Inventory to cancel.");
                add(StackQuantityAction.label(),"ON: Match the exact saved item counts for your Remembertories.\nOFF: Attempts to fill each saved slot to a full stack before dropping items.",2,0,new StackQuantityAction(this::refreshConfig));
                add(StackCombineAction.label(),"ON: Combine compatible stacks before other moves of those items.\nOFF: Move stacks without combining them.",2,1,new StackCombineAction(this::refreshConfig));
                var fields=new DelayRangeFields[1];
                var delay=new DelayRangeFields(font,p,()->{
                    if(fields[0]==null)return;
                    int prevMin=p.delayMinMs(),prevMax=p.delayMaxMs();
                    if(!fields[0].apply(p)){message="Enter valid min/max (0–10,000 ms).";return;}
                    if(p.delayMinMs()==prevMin&&p.delayMaxMs()==prevMax){message="";return;}
                    if(store.save()){message="";sorter.reset();}
                    else {p.setDelayRange(prevMin,prevMax);message="Could not save delay";}
                });
                fields[0]=delay;
                int w=(panelWidth()-6)/2;
                delay.min.setRectangle(w,20,left(),top()+108);
                delay.max.setRectangle(w,20,left()+w+6,top()+108);
                addRenderableWidget(delay.min);addRenderableWidget(delay.max);
            }
            case DISPLAY->{
                add(p.ghosts?"Saved Item Ghosts: ON":"Saved Item Ghosts: OFF","ON: Show faint saved items behind real Inventory items.\nOFF: Hide saved item previews.",0,0,()->{p.ghosts=!p.ghosts;refreshConfig();});
                add("Preferred Item Hints: "+(HoverSettings.enabled()?"ON":"OFF"),"ON: Hover a preferred slot to see its accepted items.\nOFF: Hide the preferred-item popup.",0,1,()->{HoverSettings.toggle();rebuildWidgets();});
            }
            case RECOVERY->{
                button("Save on Death: "+(p.saveOnDeath?"ON":"OFF"),"ON: Temporarily save your Inventory and death coordinates.\nOFF: Do not save a recovery inventory.\n? Recover using your manual sorting key or Auto Sort.",left(),top()+27,panelWidth(),()->{p.saveOnDeath=!p.saveOnDeath;if(!p.saveOnDeath)com.proxsyi.remembertories.sort.DeathRecovery.clear();refreshConfig();});
                button("Sort Priority: "+(p.deathSortPriority?"Death Inventory":"Selected Inventory"),"Death Inventory: Use your death layout when available.\nSelected Inventory: Keep your selected profile; use Sort Death to recover.",left(),top()+51,panelWidth(),()->{p.deathSortPriority=!p.deathSortPriority;refreshConfig();}).active=p.saveOnDeath;
                if(com.proxsyi.remembertories.sort.DeathRecovery.pending(Minecraft.getInstance(),store)){
                    button("Clear Death Recovery","Discard the temporary recovery layout. No items are dropped.",left(),top()+75,panelWidth(),()->{com.proxsyi.remembertories.sort.DeathRecovery.clear();sorter.reset();rebuildWidgets();});
                }
            }
            case PROFILES->{
                // Retain the previous callable's JVM shape for the running Hotwire session; no widget is created.
                Runnable formerKitAction=()->{KitCycle.next(store);sorter.reset();rebuildWidgets();};
                // These legacy actions stay private for the live JVM shape; the options are not exposed.
                Runnable formerScopeAction=()->{if(!store.setScope(!store.usingScope())){message="Could not switch scope";return;}KitSelection.scope(store.scopeKey());sorter.reset();rebuildWidgets();};
                button("Global Auto-Drop: "+(DropPreferences.global()?"ON":"OFF"),"ON: Drop items and quantities beyond the selected inventory in every world and server.\nOFF: Only drop for saved inventories that opt in.",left(),top()+27,panelWidth(),()->{
                    message=DropPreferences.setGlobal(!DropPreferences.global())?"":"Could not save";sorter.reset();rebuildWidgets();
                });
                Boolean local=DropPreferences.local(Minecraft.getInstance());
                Runnable formerLocalAction=()->{
                    Boolean next=local==null?Boolean.TRUE:local?Boolean.FALSE:null;
                    message=DropPreferences.setLocal(Minecraft.getInstance(),next)?"":"Could not save";sorter.reset();rebuildWidgets();
                };
            }
        }
        button("Done","Return to the inventory.",left(),top()+132,panelWidth(),this::onClose);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);g.centeredText(font,title,width/2,Math.max(6,top()-17),0xFFFFFFFF);
        if(!AntiCheatTab.active(this)&&tab==Tab.SORTING&&store!=null&&sorter!=null){
            int w=(panelWidth()-6)/2;
            g.centeredText(font,"Minimum delay (ms)",left()+w/2,top()+97,0xFFDADADA);
            g.centeredText(font,"Maximum delay (ms)",left()+w+6+w/2,top()+97,0xFFDADADA);
        }
        if(!AntiCheatTab.active(this)&&tab==Tab.RECOVERY&&store!=null&&com.proxsyi.remembertories.sort.DeathRecovery.pending(minecraft,store)){
            var coords=com.proxsyi.remembertories.sort.DeathRecovery.coordinates();
            int split=coords.indexOf(" (");
            g.centeredText(font,"Death: "+(split<0?coords:coords.substring(0,split)),width/2,top()+100,0xFFFFFFFF);
            if(split>=0)g.centeredText(font,coords.substring(split+2,coords.length()-1),width/2,top()+112,0xFFDADADA);
        }
        if(!message.isEmpty())g.centeredText(font,message,width/2,Math.min(height-12,top()+156),0xFFE7D09B);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
