package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.model.PreferenceStore;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

final class TopTabs {
    private static final Map<Screen,List<Button>> BUTTONS=new WeakHashMap<>();
    private static final Map<Screen,Integer> REQUESTS=new WeakHashMap<>();
    static void attach(Minecraft c,Screen screen,RemembertoriesClient controller,PreferenceStore store,BackgroundSorter sorter){
        var buttons=new ArrayList<Button>();
        String[] names={"Saves","Rules"};
        for(int i=0;i<2;i++){
            int page=i;
            var b=Button.builder(Component.literal(names[i]),v->{
                REQUESTS.put(screen,page);InventoryExtras.toggle(c,screen,controller,store,sorter);
            }).bounds(26+i*52,4,50,20).build();
            UiTips.set(b,i==0?"Manage saved inventories.":"Manage preferred-item rules.");
            buttons.add(b);Screens.getWidgets(screen).add(b);
        }
        BUTTONS.put(screen,buttons);
        ScreenEvents.remove(screen).register(s->{BUTTONS.remove(s);REQUESTS.remove(s);});
    }
    static int take(Screen s){Integer value=REQUESTS.remove(s);return value==null?2:value;}
    static void show(Screen s,boolean visible){
        var buttons=BUTTONS.get(s);if(buttons==null)return;
        var geo=(com.proxsyi.remembertories.mixin.ContainerScreenAccessor)s;
        int right=geo.remembertoriesLeft()+geo.remembertoriesWidth();
        int gearX=Math.min(s.width-20,right+4);
        int start=gearX+22,available=s.width-start-2;
        int width=Math.max(18,Math.min(50,(available-2)/2));
        int y=geo.remembertoriesTop();
        if(available<40){start=Math.max(2,s.width-102);width=50;y+=22;}
        for(int i=0;i<buttons.size();i++){
            var b=buttons.get(i);b.setRectangle(width,20,start+i*(width+2),Math.max(0,y));b.visible=visible;
        }
    }
}
