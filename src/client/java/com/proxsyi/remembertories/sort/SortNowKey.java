package com.proxsyi.remembertories.sort;

import com.mojang.blaze3d.platform.InputConstants;
import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.ui.PreviewMode;
import com.proxsyi.remembertories.ui.InventoryControls;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;

/** Explicit player request; no automatic sorting inside a container screen. */
public final class SortNowKey {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("remembertories-sort-key.txt");
    private static final Map<BackgroundSorter,Boolean> RUNS=new WeakHashMap<>();
    private static final Map<Screen,Button> CAPTURE=new WeakHashMap<>();
    private static final Set<BackgroundSorter> INTERRUPTED=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<BackgroundSorter> RECOVERY_BUTTON_RELEASE=Collections.newSetFromMap(new WeakHashMap<>());
    private static KeyMapping mapping;
    private static boolean late,previousDown;
    private SortNowKey(){}
    public static void register(){
        if(mapping!=null)return;
        var client=Minecraft.getInstance();
        mapping=new KeyMapping("key.remembertories.sort_now",InputConstants.KEY_B,KeyMapping.Category.INVENTORY);
        try{
            if(Files.exists(FILE))mapping.setKey(InputConstants.getKey(Files.readString(FILE).trim()));
        }catch(Exception ignored){}
        late=client==null||client.options!=null;
        if(!late)KeyMappingHelper.registerKeyMapping(mapping);
        else KeyMapping.resetMapping(); // Live reload; native Controls receives it at the next startup.
    }
    public static void attach(Screen screen,RemembertoriesClient controller,BackgroundSorter sorter){
        register();
        VisibleInputGate.install(screen,sorter);
        ScreenMouseEvents.beforeMouseClick(screen).register((s,event)->{RECOVERY_BUTTON_RELEASE.remove(sorter);if(!VisibleInputGate.locked(sorter))interruptIfActive(sorter);});
        ScreenMouseEvents.beforeMouseRelease(screen).register((s,event)->{if(RECOVERY_BUTTON_RELEASE.remove(sorter))return;if(!VisibleInputGate.locked(sorter))interruptIfActive(sorter);});
        ScreenMouseEvents.beforeMouseDrag(screen).register((s,event,dx,dy)->{if(!VisibleInputGate.locked(sorter))interruptIfActive(sorter);});
        ScreenMouseEvents.beforeMouseScroll(screen).register((s,mouseX,mouseY,horizontal,vertical)->{if(!VisibleInputGate.locked(sorter))interruptIfActive(sorter);});
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,event)->{
            if(active(sorter)){
                boolean stop=mapping.matches(event);
                boolean close=event.key()==InputConstants.KEY_ESCAPE||Minecraft.getInstance().options.keyInventory.matches(event);
                // Movement must remain available to Minecraft and any inventory movement mod.
                if(!stop&&!close&&MovementBindings.matches(Minecraft.getInstance(),event))return true;
                if(VisibleInputGate.locked(sorter)&&!stop&&!close)return false;
                interruptIfActive(sorter);
                return !stop;
            }
            Button capture=CAPTURE.remove(s);
            if(capture!=null){
                if(event.key()!=InputConstants.KEY_ESCAPE){
                    var newKey=InputConstants.getKey(event);
                    mapping.setKey(newKey);KeyMapping.resetMapping();
                    try{Files.createDirectories(FILE.getParent());Files.writeString(FILE,newKey.getName());}catch(Exception ignored){}
                    Minecraft.getInstance().options.save();
                }
                capture.setMessage(Component.literal("Sort key: "+mapping.getTranslatedKeyMessage().getString()));return false;
            }
            if(InventoryControls.editing(s)||s.getFocused() instanceof EditBox edit&&edit.isFocused())return true;
            if(!mapping.matches(event))return true;
            PreviewMode.set(controller,false);
            request(sorter);return false;
        });
        ScreenEvents.remove(screen).register(CAPTURE::remove);
    }
    public static void setting(Screen screen,List<AbstractWidget> widgets,List<int[]> positions){
        register();
        var b=Button.builder(Component.literal("Sort key: "+mapping.getTranslatedKeyMessage().getString()),button->{
            CAPTURE.put(screen,button);button.setMessage(Component.literal("Press a key…"));
        }).bounds(0,0,100,20).build();
        com.proxsyi.remembertories.ui.ScreenFittingTooltip.set(b,com.proxsyi.remembertories.ui.TooltipBullets.format("Choose a key to manually sort, in or out of your Inventory."));
        widgets.add(b);positions.add(new int[]{0,202,100,20});
        Screens.getWidgets(screen).add(b);
    }
    public static void requestDeathRecovery(BackgroundSorter sorter){
        if(active(sorter)){interruptIfActive(sorter);return;}
        request(sorter);DeathRecovery.explicitSort(true);RECOVERY_BUTTON_RELEASE.add(sorter);
    }
    private static void request(BackgroundSorter sorter){
        if(active(sorter)){interruptIfActive(sorter);return;}
        DeathRecovery.explicitSort(false);
        SortScreenOwnership.request(sorter,Minecraft.getInstance().gui.screen());
        RUNS.put(sorter,true);
    }
    private static void interruptIfActive(BackgroundSorter sorter){
        if(active(sorter)){VisibleSort.interrupt(sorter);sorter.cancelForInput();}
    }
    static boolean interrupted(BackgroundSorter sorter){return INTERRUPTED.remove(sorter);}
    public static void poll(BackgroundSorter sorter,Minecraft client){
        register();
        if(client.gui.screen()!=null){while(mapping.consumeClick()){}previousDown=false;return;}
        boolean pressed=false;
        while(mapping.consumeClick())pressed=true;
        if(pressed)request(sorter);
    }
    public static boolean active(BackgroundSorter sorter){return RUNS.containsKey(sorter);}
    public static boolean start(BackgroundSorter sorter){
        if(Boolean.TRUE.equals(RUNS.get(sorter))){RUNS.put(sorter,false);return true;}return false;
    }
    public static void finish(BackgroundSorter sorter){
        RUNS.remove(sorter);INTERRUPTED.remove(sorter);DeathRecovery.explicitSort(false);VisibleSort.cancel(sorter);
    }
    static void complete(BackgroundSorter sorter,Minecraft client){
        RUNS.remove(sorter);INTERRUPTED.remove(sorter);DeathRecovery.explicitSort(false);VisibleSort.complete(sorter,client);
    }
}
