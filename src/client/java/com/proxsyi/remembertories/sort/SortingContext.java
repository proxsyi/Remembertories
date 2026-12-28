package com.proxsyi.remembertories.sort;
import net.minecraft.client.Minecraft;
public final class SortingContext {
    private SortingContext(){}
    public static boolean server(Minecraft client){
        var integrated=client.getSingleplayerServer();
        return integrated==null||integrated.isPublished();
    }
}
