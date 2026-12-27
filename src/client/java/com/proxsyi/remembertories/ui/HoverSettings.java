package com.proxsyi.remembertories.ui;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
public final class HoverSettings {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("remembertories-hover.txt");
    private static boolean enabled=read();
    private static boolean read(){try{return !Files.exists(FILE)||!Files.readString(FILE).trim().equals("false");}catch(Exception e){return true;}}
    public static boolean enabled(){return enabled;}
    public static void toggle(){boolean old=enabled;enabled=!enabled;try{Files.createDirectories(FILE.getParent());Files.writeString(FILE,Boolean.toString(enabled));}catch(Exception e){enabled=old;}}
}
