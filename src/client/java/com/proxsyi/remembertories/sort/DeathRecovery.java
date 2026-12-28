package com.proxsyi.remembertories.sort;

import com.proxsyi.remembertories.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Client-only, session-local snapshot. No items are generated, dropped or sent to a server. */
public final class DeathRecovery {
    private static final long EXPIRY=30L*60*1_000_000_000L;
    private static final int RETURN_RADIUS=16;
    private static final long SNAPSHOT_INTERVAL=10L*1_000_000_000L;
    private static long nextSnapshotAt;
    private static LocalPlayer observed,dead;
    private static PreferenceStore store;
    private static List<ItemSpec> living;
    private static String world="";
    private static Recovery recovery;
    private static boolean arrived,announced,explicitSort;
    private record Recovery(String world,GlobalPos point,List<ItemSpec> slots,long deadline){}
    private DeathRecovery(){}

    /** Called before the native health packet changes health, on the client thread. */
    public static void death(Minecraft client){
        var player=client.player;
        if(store==null||player==null||!store.get().saveOnDeath||store.worldKey().isEmpty()||dead==player)return;
        dead=player;
        // A death packet may arrive before inventory removal. Read the final
        // live slots once at death; otherwise fall back to the periodic checkpoint.
        var atDeath=InventoryView.remember(player);
        var snapshot=atDeath.stream().anyMatch(i->!i.empty()&&!i.incomplete())?atDeath:
                observed==player&&living!=null?living:atDeath;
        var slots=snapshot.stream().map(i->i.incomplete()?ItemSpec.EMPTY:i).toList();
        recovery=new Recovery(store.worldKey(),GlobalPos.of(player.level().dimension(),player.blockPosition()),slots,System.nanoTime()+EXPIRY);
        arrived=false;announced=false;
    }

    static boolean observe(Minecraft client,PreferenceStore preferences,InventoryView.SnapshotCache cache){
        store=preferences;var player=client.player;boolean changed=false;
        if(!world.equals(preferences.worldKey())||!preferences.get().saveOnDeath){
            changed=recovery!=null;clear();living=null;nextSnapshotAt=0;observed=null;dead=null;world=preferences.worldKey();
            if(player==null||!preferences.get().saveOnDeath)return changed;
        }
        if(player==null)return changed;
        if(recovery!=null&&System.nanoTime()>=recovery.deadline()){clear();changed=true;}
        if(!player.isAlive()){
            if(dead!=player){death(client);changed=true;}
            return changed;
        }
        if(player!=observed){observed=player;living=null;nextSnapshotAt=0;dead=null;}
        // The respawn carries the server's last death position. Use it only when
        // it agrees with the captured death dimension and nearby position.
        if(recovery!=null&&!announced&&dead!=player){
            var actual=player.getLastDeathLocation();
            if(actual.isPresent()&&actual.get().dimension().equals(recovery.point().dimension())&&actual.get().pos().distSqr(recovery.point().pos())<=1024){
                recovery=new Recovery(recovery.world(),actual.get(),recovery.slots(),recovery.deadline());
            }
            announced=true;
            player.sendSystemMessage(Component.literal(hasItems(client,preferences)?"Remembertories: death inventory saved at "+coordinates()+"; return for recovery.":"Remembertories: death location saved at "+coordinates()+"."));
        }
        if(recovery!=null&&!arrived&&player.level().dimension().equals(recovery.point().dimension())&&
                player.blockPosition().distSqr(recovery.point().pos())<=RETURN_RADIUS*RETURN_RADIUS){arrived=true;changed=true;}
        // Keep only one living snapshot, refreshed at most every ten seconds.
        long now=System.nanoTime();
        if(living==null||now>=nextSnapshotAt){
            living=cache.read(player);nextSnapshotAt=now+SNAPSHOT_INTERVAL;
        }
        return changed;
    }

    public static boolean pending(Minecraft client,PreferenceStore preferences){
        return recovery!=null&&client.player!=null&&preferences.get().saveOnDeath
                &&recovery.world().equals(preferences.worldKey())&&System.nanoTime()<recovery.deadline();
    }
    public static boolean hasItems(Minecraft client,PreferenceStore preferences){
        return pending(client,preferences)&&recovery.slots().stream().anyMatch(i->!i.empty());
    }
    static boolean wanted(Minecraft client,PreferenceStore preferences){
        return hasItems(client,preferences)&&(preferences.get().deathSortPriority||explicitSort);
    }
    static void explicitSort(boolean value){explicitSort=value;}
    static InventoryPreferences preferences(Minecraft client,PreferenceStore preferences,boolean manual){
        if(!wanted(client,preferences)||!client.player.isAlive()||
                (!manual&&(!arrived||!client.player.level().dimension().equals(recovery.point().dimension()))))return null;
        var p=new InventoryPreferences();p.deathRecovery=true;p.lockedSlots=new HashSet<>(preferences.get().lockedSlots);
        p.layouts.add(new InventoryPreferences.Layout("Death Recovery",recovery.slots(),true));
        return p;
    }
    static void completeIfRestored(Minecraft client,PreferenceStore preferences,List<ItemSpec> current){
        if(hasItems(client,preferences)&&restored(recovery.slots(),current)){
            clear();client.player.sendSystemMessage(Component.literal("Remembertories: death inventory recovered."));
        }
    }
    private static boolean restored(List<ItemSpec> desired,List<ItemSpec> current){
        for(int i=0;i<desired.size();i++){
            var item=desired.get(i);if(item.empty())continue;
            if(item.match(current.get(i))<100_000||QuantityDropPolicy.quantity(current.get(i))<QuantityDropPolicy.quantity(item))return false;
        }
        return true;
    }
    public static String coordinates(){
        if(recovery==null)return "";
        BlockPos p=recovery.point().pos();
        return p.getX()+", "+p.getY()+", "+p.getZ()+" ("+recovery.point().dimension().identifier()+")";
    }
    public static void clear(){recovery=null;arrived=false;announced=false;explicitSort=false;}
}
