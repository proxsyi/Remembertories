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
    static void show(Screen s,boolean visible){var buttons=BUTTONS.get(s);if(buttons!=null)for(var b:buttons)b.visible=visible;}
}
