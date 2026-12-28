package com.proxsyi.remembertories.sort;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;
final class PhysicalMovementKey {
    static Boolean held(Minecraft c,InputConstants.Key key){
        if(key.getType()==InputConstants.Type.KEYBOARD)return InputConstants.isKeyDown(key.getValue());
        if(key.getType()==InputConstants.Type.MOUSE&&key.getValue()>=1&&key.getValue()<=32){
            try(var stack=MemoryStack.stackPush()){
                return (SDLMouse.SDL_GetMouseState(stack.mallocFloat(1),stack.mallocFloat(1))&(1<<(key.getValue()-1)))!=0;
            }
        }
        return null;
    }
}
