package com.proxsyi.remembertories.ui;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
final class SafetyTooltip {
    static void set(AbstractWidget widget,String help){
        ScreenFittingTooltip.set(widget,TooltipBullets.format(help,TooltipBullets.Tag.CHEAT_WARNING));
    }
}
