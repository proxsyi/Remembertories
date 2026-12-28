package com.proxsyi.remembertories.compat;

import com.proxsyi.remembertories.ui.PresentationMode;
import com.terraformersmc.modmenu.gui.ModsScreen;
import com.terraformersmc.modmenu.gui.widget.ModListWidget;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

/** Display-only filtering of our own row; leaves Fabric, Mod Menu configuration,
 * the underlying mod metadata, and all other mods untouched. */
public final class ModMenuPresentation {
    private ModMenuPresentation(){}
    public static void attach(Screen screen){
        if(!(screen instanceof ModsScreen mods))return;
        filter(mods);
        ScreenEvents.beforeExtract(screen).register((s,g,x,y,d)->filter(mods));
    }
    private static void filter(ModsScreen screen){
        if(!PresentationMode.active())return;
        for(var child:screen.children()){
            if(!(child instanceof ModListWidget list))continue;
            var entries=list.children();
            if(entries.stream().noneMatch(e->e.getMod().getId().equals("remembertories")))continue;
            var selected=list.getSelected();
            var visible=entries.stream().filter(e->!e.getMod().getId().equals("remembertories")).toList();
            list.replaceEntries(visible);
            if(selected!=null&&visible.contains(selected))list.setSelected(selected);
            else if(!visible.isEmpty())list.setSelected(visible.getFirst());
            else list.setSelected(null);
        }
    }
}
