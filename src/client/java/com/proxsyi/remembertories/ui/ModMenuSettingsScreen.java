package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.time.Duration;

public final class ModMenuSettingsScreen extends Screen {
    private final Screen parent;
    private final PreferenceStore store;
    private final BackgroundSorter sorter;
    private String message="";
    public ModMenuSettingsScreen(Screen parent,PreferenceStore store,BackgroundSorter sorter){
        super(Component.literal("Remembertories"));this.parent=parent;this.store=store;this.sorter=sorter;
    }
    private Button add(String label,int row,int col,Runnable action){
        int w=Math.min(150,(width-28)/2),x=width/2-w-3+col*(w+6);
        var b=addRenderableWidget(Button.builder(Component.literal(label),v->action.run()).bounds(x,Math.max(26,height/2-76)+row*23,w,20).build());
        b.setTooltipDelay(Duration.ZERO);return b;
    }
    private void refreshConfig(){message=store.save()?"Saved":"Could not save";sorter.reset();rebuildWidgets();}
    @Override protected void init(){
        if(store==null||sorter==null){add("Back",5,0,this::onClose);return;}
        var p=store.get();
        add(DisplaySettings.label(),0,0,()->{DisplaySettings.toggle();rebuildWidgets();});
        add(p.enabled?"Sorting: ON":"Sorting: OFF",0,1,()->{p.enabled=!p.enabled;refreshConfig();});
        add(switch(p.mode){case AUTO->"Auto (instant)";case INSTANT->"Instant";case DELAYED->"Delayed";},1,0,()->{
            p.mode=InventoryPreferences.Mode.values()[(p.mode.ordinal()+1)%3];refreshConfig();
        });
        add("Delay: "+p.delayTicks+" ticks",1,1,()->{p.delayTicks=p.delayTicks>=40?2:p.delayTicks+1;refreshConfig();});
        add(p.ghosts?"Ghosts: ON":"Ghosts: OFF",2,0,()->{p.ghosts=!p.ghosts;refreshConfig();});
        add("Hover hints: "+(HoverSettings.enabled()?"ON":"OFF"),2,1,()->{HoverSettings.toggle();rebuildWidgets();});
        add("Type sorting: "+(TypeSort.enabled()?"ON":"OFF"),3,0,()->{TypeSort.setEnabled(!TypeSort.enabled());sorter.reset();rebuildWidgets();});
        add("Kit: "+(KitSelection.auto()?"Auto":KitSelection.selectedName()),3,1,()->{KitSelection.selectAuto();sorter.reset();rebuildWidgets();});
        add("Global drop: "+(DropPreferences.global()?"ON":"OFF"),4,0,()->{
            message=DropPreferences.setGlobal(!DropPreferences.global())?"Saved":"Could not save";sorter.reset();rebuildWidgets();
        });
        add(store.usingScope()?"World/server profile":"Global profile",4,1,()->{store.setScope(!store.usingScope());sorter.reset();rebuildWidgets();}).active=store.hasContext();
        Boolean local=DropPreferences.local(Minecraft.getInstance());
        add("World drop: "+(local==null?"inherit":local?"ON":"OFF"),5,0,()->{
            Boolean next=local==null?Boolean.TRUE:local?Boolean.FALSE:null;
            message=DropPreferences.setLocal(Minecraft.getInstance(),next)?"Saved":"Could not save";sorter.reset();rebuildWidgets();
        }).active=store.hasContext();
        add("Done",5,1,this::onClose);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);g.centeredText(font,title,width/2,Math.max(6,height/2-100),0xFFFFFFFF);
        if(!message.isEmpty())g.centeredText(font,message,width/2,Math.min(height-12,height/2+70),0xFFE7D09B);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
