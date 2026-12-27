package com.proxsyi.remembertories.ui;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;

public final class DisplaySettings {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("remembertories-display.txt");
    private static boolean inventory=read();
    private static boolean read(){try{return Files.exists(FILE)&&Files.readString(FILE).trim().equals("inventory");}catch(Exception e){return false;}}
    public static boolean inventory(){return !FabricLoader.getInstance().isModLoaded("modmenu")||inventory;}
    public static void toggle(){boolean old=inventory;inventory=!inventory;try{Files.createDirectories(FILE.getParent());Files.writeString(FILE,inventory?"inventory":"modmenu");}catch(Exception e){inventory=old;}}
    public static String label(){return inventory?"Settings: Both":"Settings: Mod Menu";}
    static void setting(Screen screen,List<AbstractWidget> widgets,List<int[]> positions){
        var b=Button.builder(Component.literal(label()),v->{toggle();v.setMessage(Component.literal(label()));}).bounds(0,0,100,20).build();
        UiTips.set(b,"Show settings in both the inventory and Mod Menu, or Mod Menu only.");
        widgets.add(b);positions.add(new int[]{0,224,100,20});Screens.getWidgets(screen).add(b);
    }
}
