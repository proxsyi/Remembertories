package com.proxsyi.remembertories.ui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/** Crisp 12-pixel gear instead of a font-dependent Unicode symbol. */
final class SettingsGlyph {
    private static final String[] PIXELS={
        ".....##.....",
        "..#..##..#..",
        ".###.##.###.",
        "..########..",
        "...##..##...",
        "####....####",
        "####....####",
        "...##..##...",
        "..########..",
        ".###.##.###.",
        "..#..##..#..",
        ".....##....."
    };
    private SettingsGlyph(){}
    static void attach(Screen screen, Button button){
        ScreenEvents.afterExtract(screen).register((s,g,mx,my,d)->draw(g,button));
    }
    private static void draw(GuiGraphicsExtractor g,Button b){
        if(!b.visible)return;
        int x=b.getX()+(b.getWidth()-12)/2,y=b.getY()+(b.getHeight()-12)/2;
        // Slight dark offset and a hard-edged light face match vanilla GUI item sprites.
        for(int r=0;r<PIXELS.length;r++)for(int c=0;c<12;c++)if(PIXELS[r].charAt(c)=='#')
            g.fill(x+c+1,y+r+1,x+c+2,y+r+2,0xFF343434);
        for(int r=0;r<PIXELS.length;r++)for(int c=0;c<12;c++)if(PIXELS[r].charAt(c)=='#'){
            int color=r<5?0xFFF1F1F1:r<9?0xFFCDCDCD:0xFF9B9B9B;
            g.fill(x+c,y+r,x+c+1,y+r+1,color);
        }
    }
}
