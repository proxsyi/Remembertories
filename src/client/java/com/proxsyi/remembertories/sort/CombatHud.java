package com.proxsyi.remembertories.sort;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Temporary combat overlay; never changes actual XP. */
final class CombatHud {
    private static boolean installed;
    static void install(){
        CombatHudOverlay.install(installed,CombatHud::render);
        installed=true;
    }
    private static void render(GuiGraphicsExtractor g,DeltaTracker delta){
        var client=Minecraft.getInstance();
        long now=System.nanoTime();
        if(com.proxsyi.remembertories.ui.PresentationMode.active()||client.gui.hud.isHidden()||!com.proxsyi.remembertories.model.CombatHudSettings.shown()||!CombatPause.active(client,now))return;
        int seconds=(int)Math.clamp(CombatPause.secondsLeft(now),1,7);
        int x=(g.guiWidth()-182)/2,y=g.guiHeight()-29;
        for(int i=0;i<7;i++){
            int left=x+i*26,right=left+25;
            g.fill(left,y,right,y+5,0xFF3B171C);
            if(i<seconds){
                g.fill(left+1,y+1,right-1,y+4,0xFFE84D58);
                g.fill(left+1,y+1,right-1,y+2,0xFFFF9296);
            }
        }
        String label=seconds+"s";
        g.text(client.font,label,x-client.font.width(label)-4,y-2,0xFFFF686D,true);
    }
}
