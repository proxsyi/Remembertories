package com.proxsyi.remembertories.model;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
/** Cosmetic display preference; never changes the sorting pause. */
public final class CombatHudSettings {
    private static Path file;
    private static boolean shown=true;
    private CombatHudSettings(){}
    public static boolean shown(){
        if(file==null){
            file=FabricLoader.getInstance().getConfigDir().resolve("remembertories-combat-hud.txt");
            try{if(Files.exists(file))shown=!Files.readString(file).strip().equalsIgnoreCase("false");}catch(Exception ignored){}
        }
        return shown;
    }
    public static boolean toggle(){
        boolean next=!shown();
        try{
            Files.createDirectories(file.getParent());
            var tmp=file.resolveSibling(file.getFileName()+".tmp");
            Files.writeString(tmp,Boolean.toString(next));
            try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
            shown=next;return true;
        }catch(Exception ignored){return false;}
    }
}
