package com.proxsyi.remembertories.model;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Destructive behavior is disabled unless explicitly chosen by the player. */
public final class DropPreferences {
    private static final Path PATH=FabricLoader.getInstance().getConfigDir().resolve("remembertories-drop.json");
    private static final Gson GSON=new Gson();
    private static boolean unreadable;
    private static Data data=load();
    private static final class Data {
        boolean global;
        Map<String,Boolean> contexts=new HashMap<>();
        Set<String> layouts=new HashSet<>();
    }
    private static Data load(){
        try{
            if(!Files.exists(PATH))return new Data();
            if(Files.size(PATH)>1_000_000)throw new IllegalStateException();
            var d=GSON.fromJson(Files.readString(PATH),Data.class);
            if(d==null||d.contexts==null||d.layouts==null)throw new IllegalStateException();
            return d;
        }catch(Exception e){unreadable=true;return new Data();}
    }
    private static boolean save(){
        if(unreadable)return false;
        try{
            Files.createDirectories(PATH.getParent());
            Path temp=PATH.resolveSibling(PATH.getFileName()+".tmp");
            Files.writeString(temp,GSON.toJson(data));
            try{Files.move(temp,PATH,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,PATH,StandardCopyOption.REPLACE_EXISTING);}
            return true;
        }catch(Exception e){return false;}
    }
    private static String context(Minecraft c){
        try{
            String key="";
            if(c.getSingleplayerServer()!=null)key="world:"+c.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            else if(c.getCurrentServer()!=null)key="server:"+c.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT);
            return key.isEmpty()?"":HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)));
        }catch(Exception e){return "";}
    }
    private static String layoutKey(Minecraft c, PreferenceStore store, String name){
        return (store.usingScope()?context(c):"global")+":"+name;
    }
    public static boolean global(){return data.global&&!unreadable;}
    public static Boolean local(Minecraft c){return data.contexts.get(context(c));}
    public static boolean layout(Minecraft c,PreferenceStore s,String name){
        return !unreadable&&data.layouts.contains(layoutKey(c,s,name));
    }
    public static boolean setGlobal(boolean enabled){
        boolean previous=data.global;data.global=enabled;if(save())return true;data.global=previous;return false;
    }
    public static boolean setLocal(Minecraft c,Boolean enabled){
        String key=context(c);if(key.isEmpty())return false;
        Boolean previous=data.contexts.get(key);
        if(enabled==null)data.contexts.remove(key);else data.contexts.put(key,enabled);
        if(save())return true;
        if(previous==null)data.contexts.remove(key);else data.contexts.put(key,previous);return false;
    }
    public static boolean setLayout(Minecraft c,PreferenceStore s,String name,boolean enabled){
        String key=layoutKey(c,s,name);boolean previous=data.layouts.contains(key);
        if(enabled)data.layouts.add(key);else data.layouts.remove(key);
        if(save())return true;
        if(previous)data.layouts.add(key);else data.layouts.remove(key);return false;
    }
    public static boolean enabled(Minecraft c,PreferenceStore store){
        if(unreadable)return false;
        Boolean local=local(c);
        if(local!=null?local:data.global)return true;
        int selected=KitSelection.current(store);
        if(selected>=0&&layout(c,store,store.get().layouts.get(selected).name()))return true;
        return false;
    }
}
