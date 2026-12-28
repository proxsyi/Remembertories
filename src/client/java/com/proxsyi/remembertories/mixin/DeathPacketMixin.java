package com.proxsyi.remembertories.mixin;
import com.proxsyi.remembertories.sort.DeathRecovery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientPacketListener.class)
public abstract class DeathPacketMixin {
    @Inject(method="handlePlayerCombatKill",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;"))
    private void remembertoriesCombatDeath(ClientboundPlayerCombatKillPacket packet,CallbackInfo ci){
        var client=Minecraft.getInstance();
        if(client.player!=null&&packet.playerId()==client.player.getId())DeathRecovery.death(client);
    }
    @Inject(method="handleSetHealth",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;hurtTo(F)V"))
    private void remembertoriesDeath(ClientboundSetHealthPacket packet,CallbackInfo ci){
        if(packet.getHealth()<=0)DeathRecovery.death(Minecraft.getInstance());
    }
}
