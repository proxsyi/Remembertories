package com.proxsyi.remembertories.sort;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
final class PhysicalMovementKey {
    static Boolean held(Minecraft c,InputConstants.Key key){
        if(key.getType()==InputConstants.Type.KEYSYM)return InputConstants.isKeyDown(c.getWindow(),key.getValue());
        if(key.getType()==InputConstants.Type.MOUSE)return GLFW.glfwGetMouseButton(c.getWindow().handle(),key.getValue())==GLFW.GLFW_PRESS;
        return null;
    }
}
