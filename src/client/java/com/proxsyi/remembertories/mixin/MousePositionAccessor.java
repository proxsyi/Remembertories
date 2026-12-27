package com.proxsyi.remembertories.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Keep the inventory hover position in sync with the native cursor warp. */
@Mixin(MouseHandler.class)
public interface MousePositionAccessor {
    @Accessor("xpos") void remembertoriesX(double x);
    @Accessor("ypos") void remembertoriesY(double y);
}
