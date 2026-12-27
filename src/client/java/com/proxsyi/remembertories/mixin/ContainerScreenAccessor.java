package com.proxsyi.remembertories.mixin;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos") int remembertoriesLeft();
    @Accessor("topPos") int remembertoriesTop();
    @Accessor("imageWidth") int remembertoriesWidth();
}
