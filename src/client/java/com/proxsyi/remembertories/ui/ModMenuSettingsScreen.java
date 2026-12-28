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
    private enum Tab { SORTING, DISPLAY, PROFILES }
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
    private int top(){return Math.max(24,height/2-(!AntiCheatTab.active(this)&&(tab==Tab.SORTING||tab==Tab.PROFILES)?82:58));}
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
        String[] titles={"Sorting","Display",panelWidth()<306?"Profiles":"Profiles & Drop"};
        String[] tips={"Sorting and matching.","Inventory item overlays.","Profile scope and auto-drop."};
        int tw=(panelWidth()-12)/4;
        boolean anti=AntiCheatTab.active(this);
        for(int i=0;i<titles.length;i++){
            Tab selected=Tab.values()[i];
            button(titles[i],tips[i],left()+i*(tw+4),top(),tw,()->{AntiCheatTab.clear(this);tab=selected;message="";rebuildWidgets();}).active=anti||tab!=selected;
        }
        button("Anti-Cheat","PvP and offhand safeguards.",left()+3*(tw+4),top(),tw,new AntiCheatTab(this)).active=!anti;
        var p=store.get();
        if(anti){
                var combat=new CombatModeAction();
                var combatButton=add(CombatModeAction.label(),"",0,0,combat);
                combat.bind(combatButton);
                SafetyTooltip.set(combatButton,"ON: Hitting a player with a weapon enters combat for 7 seconds.\nSorting pauses until the combat timer ends.\nOFF: Allow sorting during PvP.");
                var totem=new AutoTotemAction(sorter::reset);
                var totemButton=add(AutoTotemAction.label(),"",0,1,totem);
                totem.bind(totemButton);
                SafetyTooltip.set(totemButton,"ON: Prevent automatic Totem of Undying placement in Offhand.\nOFF: Allow automatic placement in Offhand.\n? Manual Sorting is unaffected.");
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
                delay.min.setRectangle(w,20,left(),top()+84);
                delay.max.setRectangle(w,20,left()+w+6,top()+84);
                addRenderableWidget(delay.min);addRenderableWidget(delay.max);
            }
            case DISPLAY->{
                add(p.ghosts?"Saved Item Ghosts: ON":"Saved Item Ghosts: OFF","ON: Show faint saved items behind real Inventory items.\nOFF: Hide saved item previews.",0,0,()->{p.ghosts=!p.ghosts;refreshConfig();});
                add("Preferred Item Hints: "+(HoverSettings.enabled()?"ON":"OFF"),"ON: Hover a preferred slot to see its accepted items.\nOFF: Hide the preferred-item popup.",0,1,()->{HoverSettings.toggle();rebuildWidgets();});
            }
            case PROFILES->{
                // Retain the previous callable's JVM shape for the running Hotwire session; no widget is created.
                Runnable formerKitAction=()->{KitCycle.next(store);sorter.reset();rebuildWidgets();};
                button("Saved Inventories: "+(store.usingScope()?"Local":"Global"),"Global: Use saved inventories in every world and server.\nLocal: Use saved inventories only in the current world or server.",left(),top()+27,panelWidth(),()->{if(!store.setScope(!store.usingScope())){message="Could not switch scope";return;}KitSelection.scope(store.scopeKey());sorter.reset();rebuildWidgets();}).active=store.hasContext();
                button("Global Auto-Drop: "+(DropPreferences.global()?"ON":"OFF"),"ON: Automatically drop items outside the selected saved inventory in every world and server.\nOFF: Only drop for saved inventories that opt in.\n? Local Auto-Drop can override this setting.",left(),top()+51,panelWidth(),()->{
                    message=DropPreferences.setGlobal(!DropPreferences.global())?"":"Could not save";sorter.reset();rebuildWidgets();
                });
                Boolean local=DropPreferences.local(Minecraft.getInstance());
                button("Local Auto-Drop: "+(local==null?"Use Global":local?"ON":"OFF"),"Use Global: Follow the global and saved inventory settings.\nON: Automatically drop extra items in this world or server.\nOFF: Never automatically drop items here.",left(),top()+75,panelWidth(),()->{
                    Boolean next=local==null?Boolean.TRUE:local?Boolean.FALSE:null;
                    message=DropPreferences.setLocal(Minecraft.getInstance(),next)?"":"Could not save";sorter.reset();rebuildWidgets();
                }).active=store.hasContext();
            }
        }
        button("Done","Return to the inventory.",left(),top()+(!anti&&(tab==Tab.SORTING||tab==Tab.PROFILES)?108:86),panelWidth(),this::onClose);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);g.centeredText(font,title,width/2,Math.max(6,top()-17),0xFFFFFFFF);
        if(!AntiCheatTab.active(this)&&tab==Tab.SORTING&&store!=null&&sorter!=null){
            int w=(panelWidth()-6)/2;
            g.centeredText(font,"Minimum delay (ms)",left()+w/2,top()+73,0xFFDADADA);
            g.centeredText(font,"Maximum delay (ms)",left()+w+6+w/2,top()+73,0xFFDADADA);
        }
        if(!message.isEmpty())g.centeredText(font,message,width/2,Math.min(height-12,top()+(!AntiCheatTab.active(this)&&(tab==Tab.SORTING||tab==Tab.PROFILES)?132:112)),0xFFE7D09B);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
