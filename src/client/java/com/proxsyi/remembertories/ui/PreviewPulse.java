package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.ItemSpec;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A slow fade in the background; the vanilla item is rendered above it. */
public final class PreviewPulse {
    private static boolean pulsing;
    private PreviewPulse() {}
    public static void draw(GuiGraphicsExtractor g,ItemSpec item,int x,int y,boolean preview){
        pulsing=preview;
        try{
            if(preview){
                double wave=(1+Math.sin(System.nanoTime()/1_000_000_000.0*Math.PI*2/2.8))/2;
                int alpha=14+(int)(wave*28);
                g.fill(x,y,x+16,y+16,(alpha<<24)|0xF7E9BC);
            }
            Ghosts.draw(g,item,x,y,false);
        }finally{pulsing=false;}
    }
    static int mask(){
        if(!pulsing)return 0x8C7A7A7A;
        double wave=(1+Math.sin(System.nanoTime()/1_000_000_000.0*Math.PI*2/2.8))/2;
        int alpha=96+(int)(wave*65);
        return (alpha<<24)|0x7A7A7A;
    }
}
