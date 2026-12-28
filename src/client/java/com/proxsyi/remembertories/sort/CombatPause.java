package com.proxsyi.remembertories.sort;

import com.proxsyi.remembertories.model.CombatSettings;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** Only outgoing player-targeted weapon attacks; no damage or incoming-hit listener. */
final class CombatPause {
    private static final long COOLDOWN_NANOS=7_000_000_000L;
    private static boolean installed;
    private static LocalPlayer owner;
    private static long until;

    static void install(){
        CombatHud.install();
        if(installed)return;
        installed=true;
        AttackEntityCallback.EVENT.register((attacker,level,hand,target,hit)->{
            var client=Minecraft.getInstance();
            if(client.player==attacker&&target instanceof Player victim&&victim!=attacker&&
                    victim.isAlive()&&attacker.isAlive()&&!attacker.isSpectator()&&
                    WeaponClassification.weapon(attacker.getItemInHand(hand))){
                note(client.player,System.nanoTime());
            }
            return InteractionResult.PASS;
        });
    }
    static void note(LocalPlayer player,long now){
        owner=player;until=now+COOLDOWN_NANOS;
    }
    static boolean active(Minecraft client,long now){
        if(owner!=client.player){owner=null;until=0;return false;}
        return owner!=null&&now<until&&client.gameMode!=null&&CombatSettings.mode().enabled(client.gameMode.getPlayerMode()==GameType.SURVIVAL);
    }
    static long secondsLeft(long now){return Math.max(0,(until-now+999_999_999L)/1_000_000_000L);}
}
