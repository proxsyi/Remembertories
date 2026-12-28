package com.proxsyi.remembertories.sort;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/** Preserve normal player movement input without replacing Minecraft's screen-movement policy. */
final class MovementBindings {
    private MovementBindings(){}
    static boolean matches(Minecraft c,KeyEvent event){
        var o=c.options;
        return o.keyUp.matches(event)||o.keyDown.matches(event)||o.keyLeft.matches(event)||o.keyRight.matches(event)
            ||o.keyJump.matches(event)||o.keyShift.matches(event)||o.keySprint.matches(event);
    }
    // Only restore real held movement after our auto-close. Never inject movement while a screen is open.
    static void restoreHeld(Minecraft c){
        if(c.player==null||c.gui.screen()!=null||!c.isWindowActive()||!c.getWindow().isFocused())return;
        var o=c.options;
        restore(c,o.keyUp);restore(c,o.keyDown);restore(c,o.keyLeft);restore(c,o.keyRight);restore(c,o.keyJump);
        if(!o.toggleCrouch().get())restore(c,o.keyShift);
        if(!o.toggleSprint().get())restore(c,o.keySprint);
    }
    private static void restore(Minecraft c,KeyMapping mapping){
        if(mapping.isUnbound())return;
        try{
            var key=InputConstants.getKey(mapping.saveString());
            Boolean held=PhysicalMovementKey.held(c,key);
            if(held!=null)mapping.setDown(held);
        }catch(RuntimeException ignored){}
    }
}
