package com.proxsyi.remembertories.model;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
public final class AutoTotemSettings {
    private static Path path;
    private static boolean blocked=true;
    private AutoTotemSettings(){}
    public static boolean blocked(){
        if(path==null){
            path=FabricLoader.getInstance().getConfigDir().resolve("remembertories-block-auto-totem.txt");
            try{if(Files.exists(path))blocked=!"false".equalsIgnoreCase(Files.readString(path).strip());}catch(Exception ignored){}
        }
        return blocked;
    }
    public static boolean toggle(){
        boolean next=!blocked();
        try{
            Files.createDirectories(path.getParent());
            var tmp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(tmp,Boolean.toString(next));
            try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            blocked=next;return true;
        }catch(Exception ignored){return false;}
    }
}
