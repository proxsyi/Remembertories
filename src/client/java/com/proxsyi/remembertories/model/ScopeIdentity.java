package com.proxsyi.remembertories.model;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** One cached identity for local layouts, active kits and world/server drop preferences. */
final class ScopeIdentity {
    private static Object owner;
    private static String address="", key="";
    private ScopeIdentity(){}
    static String current(Minecraft client){
        var world=client.getSingleplayerServer();
        var connection=client.getConnection();
        var server=world==null&&connection!=null?connection.getServerData():null;
        if(world==null&&connection!=null&&server==null)server=client.getCurrentServer();
        Object identity=world!=null?world:server;
        String endpoint=server==null||server.ip==null?"":server.ip.trim().toLowerCase(Locale.ROOT);
        if(owner==identity&&address.equals(endpoint))return key;
        String value="";
        try{
            if(world!=null)value="world:"+world.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            else if(!endpoint.isBlank())value="server:"+endpoint;
            if(!value.isEmpty())value=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        }catch(Exception ignored){value="";}
        owner=identity;address=endpoint;key=value;return key;
    }
}
