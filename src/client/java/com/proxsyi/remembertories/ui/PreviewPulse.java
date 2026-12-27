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
                double wave=(1+Math.sin(System.nanoTime()/1_000_000_000.0*Math.PI*2/2.4))/2;
                float scale=.77f+(float)wave*.23f;
                g.pose().pushMatrix();
                g.pose().translate(x+8f,y+8f);g.pose().scale(scale,scale);
                Ghosts.draw(g,item,-8,-8,false);
                g.pose().popMatrix();
            }else Ghosts.draw(g,item,x,y,false);
        }finally{pulsing=false;}
    }
    static int mask(){
        if(!pulsing)return 0x8C7A7A7A;
        return 0;
    }
}
