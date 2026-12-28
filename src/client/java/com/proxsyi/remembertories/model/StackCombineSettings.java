package com.proxsyi.remembertories.model;
import java.nio.file.*;
public final class StackCombineSettings {
    private static Path path;
    private static boolean enabled=true;
    private StackCombineSettings(){}
    public static void configure(Path file){
        if(path!=null)return;
        path=file;
        try{if(Files.exists(path))enabled=Boolean.parseBoolean(Files.readString(path).strip());}catch(Exception ignored){}
    }
    public static boolean enabled(){return enabled;}
    public static boolean setEnabled(boolean value){
        if(path!=null)try{
            Files.createDirectories(path.getParent());
            Path tmp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(tmp,Boolean.toString(value));
            try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(Exception e){return false;}
        enabled=value;return true;
    }
}
