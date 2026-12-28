package com.proxsyi.remembertories.model;

import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

/** Global combat preference, independent of which inventory is selected. */
public final class CombatSettings {
    public enum Mode { ON, EXCEPT_SURVIVAL, OFF;
        public boolean enabled(boolean survival){return this!=OFF&&(this!=EXCEPT_SURVIVAL||!survival);}
    }
    private static Path file;
    private static Mode mode=Mode.ON;
    private CombatSettings(){}
    private static void load(){
        if(file!=null)return;
        file=FabricLoader.getInstance().getConfigDir().resolve("remembertories-combat.txt");
        try{if(Files.exists(file))mode=Mode.valueOf(Files.readString(file).strip());}
        catch(Exception ignored){}
    }
    public static Mode mode(){load();return mode;}
    public static boolean cycle(){
        load();var next=Mode.values()[(mode.ordinal()+1)%Mode.values().length];
        try{
            Files.createDirectories(file.getParent());
            var temp=file.resolveSibling(file.getFileName()+".tmp");
            Files.writeString(temp,next.name());
            try{Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
            mode=next;return true;
        }catch(Exception ignored){return false;}
    }
}
