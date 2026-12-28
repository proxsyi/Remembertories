package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.compat.ModMenuPresentation;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Session-local presentation state. Never modifies the loader's mod registry. */
public final class PresentationMode {
    private static boolean active,installed;
    private PresentationMode(){}
    public static boolean active(){return active;}
    public static void install(){
        if(installed)return;
        installed=true;
        ClientSendMessageEvents.ALLOW_COMMAND.register(message->{
            if(!message.equals("rhu"))return true;
            active=!active;
            return false;
        });
        if(FabricLoader.getInstance().isModLoaded("modmenu")){
            ScreenEvents.AFTER_INIT.register((client,screen,width,height)->ModMenuPresentation.attach(screen));
        }
    }
}
