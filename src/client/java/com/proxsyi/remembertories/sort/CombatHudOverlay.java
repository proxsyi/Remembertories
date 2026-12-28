package com.proxsyi.remembertories.sort;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.resources.Identifier;
final class CombatHudOverlay {
    private static boolean installed;
    static void install(boolean old,HudElement element){
        if(installed)return;
        var overlay=Identifier.fromNamespaceAndPath("remembertories","combat_countdown");
        if(old)HudElementRegistry.removeElement(Identifier.fromNamespaceAndPath("remembertories","combat_pause"));
        HudElementRegistry.addLast(overlay,element);
        installed=true;
    }
}
