package com.proxsyi.remembertories.model;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
public final class VisibleModeSettings {
    private static Path path;
    private static boolean interruptible;
    private VisibleModeSettings(){}
    public static boolean interruptible(){
        if(path==null){
            path=FabricLoader.getInstance().getConfigDir().resolve("remembertories-visible-input.txt");
            try{if(Files.exists(path))interruptible=Boolean.parseBoolean(Files.readString(path).strip());}catch(Exception ignored){}
        }
        return interruptible;
    }
    public static String label(InventoryPreferences p){
        return !p.visibleSort?"Background Sort":interruptible()?"Visible Sort (Mouse Cancel)":"Visible Sort (Locked Cursor)";
    }
    public static boolean cycle(InventoryPreferences p){
        boolean old=interruptible();boolean next=p.visibleSort&&!old;
        boolean visible=!p.visibleSort||next;
        try{
            Files.createDirectories(path.getParent());
            var tmp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(tmp,Boolean.toString(next));
            try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            interruptible=next;p.visibleSort=visible;return true;
        }catch(Exception ignored){return false;}
    }
}
