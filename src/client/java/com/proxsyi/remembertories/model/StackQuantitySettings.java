package com.proxsyi.remembertories.model;
import java.nio.file.*;
/** Count snapshots are always recorded. This option chooses the target capacity. */
public final class StackQuantitySettings {
    private static Path path;
    private static boolean exact;
    private StackQuantitySettings(){}
    public static void configure(Path file){
        if(path!=null)return;
        path=file;
        try{if(Files.exists(path))exact=Boolean.parseBoolean(Files.readString(path).strip());}catch(Exception ignored){}
    }
    public static boolean exact(){return exact;}
    public static boolean setExact(boolean value){
        if(path!=null)try{
            Files.createDirectories(path.getParent());
            Path temp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(temp,Boolean.toString(value));
            try{Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(Exception e){return false;}
        exact=value;return true;
    }
    public static int target(ItemSpec saved,int capacity){
        return exact&&QuantityDropPolicy.hasCount(saved)?Math.min(capacity,QuantityDropPolicy.quantity(saved)):capacity;
    }
}
