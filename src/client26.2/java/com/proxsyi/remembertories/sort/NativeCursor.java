package com.proxsyi.remembertories.sort;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

final class NativeCursor {
    static void point(Window window,double x,double y){GLFW.glfwSetCursorPos(window.handle(),x,y);}
    static double[] position(Window window){
        try(var memory=MemoryStack.stackPush()){
            var px=memory.mallocDouble(1);var py=memory.mallocDouble(1);
            GLFW.glfwGetCursorPos(window.handle(),px,py);
            return new double[]{px.get(0),py.get(0)};
        }
    }
    static boolean at(Window window,double x,double y){
        try(var memory=MemoryStack.stackPush()){
            var px=memory.mallocDouble(1);var py=memory.mallocDouble(1);
            GLFW.glfwGetCursorPos(window.handle(),px,py);
            return Math.abs(px.get(0)-x)<=2&&Math.abs(py.get(0)-y)<=2;
        }
    }
}
