package com.proxsyi.remembertories.ui;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** One tooltip component containing uniformly spaced text, without vanilla item-title padding. */
final class FlatTooltipText implements TooltipComponent, ClientTooltipComponent {
    static {
        ClientTooltipComponentCallback.EVENT.register(data->data instanceof FlatTooltipText text?text:null);
    }
    private final List<FormattedCharSequence> lines;
    FlatTooltipText(List<FormattedCharSequence> lines){this.lines=lines;}
    @Override public int getWidth(Font font){return lines.stream().mapToInt(font::width).max().orElse(0);}
    // Vanilla subtracts two pixels from a one-component tooltip's total height.
    @Override public int getHeight(Font font){return lines.size()*10+2;}
    @Override public void extractText(GuiGraphicsExtractor graphics,Font font,int x,int y){
        for(var line:lines){graphics.text(font,line,x,y,0xFFFFFFFF,true);y+=10;}
    }
}
