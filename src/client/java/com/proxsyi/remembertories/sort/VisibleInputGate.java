package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.VisibleModeSettings;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.gui.screens.Screen;
final class VisibleInputGate {
    private static final Set<Screen> HOOKED=Collections.newSetFromMap(new WeakHashMap<>());
    static boolean locked(BackgroundSorter sorter){return VisibleSort.active(sorter)&&!VisibleModeSettings.interruptible();}
    static void install(Screen screen,BackgroundSorter sorter){
        if(!HOOKED.add(screen))return;
        ScreenMouseEvents.allowMouseClick(screen).register((s,event)->!locked(sorter));
        ScreenMouseEvents.allowMouseRelease(screen).register((s,event)->!locked(sorter));
        ScreenMouseEvents.allowMouseDrag(screen).register((s,event,dx,dy)->!locked(sorter));
        ScreenMouseEvents.allowMouseScroll(screen).register((s,x,y,h,v)->!locked(sorter));
        ScreenKeyboardEvents.allowCharType(screen).register((s,event)->!locked(sorter));
        ScreenEvents.remove(screen).register(HOOKED::remove);
    }
}
