package com.proxsyi.remembertories.sort;
import java.util.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.proxsyi.remembertories.model.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.item.ItemStack;
final class TypeSortUpgrade {
    private static String lastRaw="",lastHash="global";
    static void scope(Minecraft client,PreferenceStore store){
        String raw="";
        if(store.usingScope()){
            if(client.getSingleplayerServer()!=null)raw="world:"+client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            else if(client.getCurrentServer()!=null)raw="server:"+client.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT);
        }
        if(!raw.equals(lastRaw)){
            lastRaw=raw;lastHash="global";
            try{if(!raw.isEmpty())lastHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}catch(Exception ignored){}
        }
        KitSelection.scope(lastHash);
    }
    static boolean migrate(LocalPlayer player, InventoryPreferences p){
        var path=FabricLoader.getInstance().getConfigDir();
        TypeSort.configure(path.resolve("remembertories-types.txt"));
        KitSelection.configure(path.resolve("remembertories-kit.txt"));
        if(player==null)return false;
        boolean changed=false;
        for(int j=0;j<p.layouts.size();j++){
            var layout=p.layouts.get(j);
            var slots=new ArrayList<>(layout.slots());
            boolean modified=slots.size()!=41;
            while(slots.size()<41)slots.add(ItemSpec.EMPTY);
            for(int i=0;i<slots.size();i++){
                var original=slots.get(i);
                var next=classify(player,original);
                if(!next.equals(original)){slots.set(i,next);modified=true;}
            }
            if(modified){p.layouts.set(j,new InventoryPreferences.Layout(layout.name(),slots,layout.enabled()));changed=true;}
        }
        for(int i=0;i<p.rules.size();i++){
            var rule=p.rules.get(i);var next=classify(player,rule.item());
            if(!next.equals(rule.item())){p.rules.set(i,new InventoryPreferences.Rule(next,rule.condition(),rule.trigger(),rule.slots()));changed=true;}
        }
        return changed;
    }
    private static ItemSpec classify(LocalPlayer player,ItemSpec item){
        if(item.empty()||TypeSort.isSelector(item)||item.tags().contains("remembertories:ranked"))return item;
        var tags=new TreeSet<>(item.tags());
        try{
            if(!item.encoded().isBlank()){
                var ops=player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
                var stack=ItemStack.CODEC.parse(ops,JsonParser.parseString(item.encoded())).result().orElse(ItemStack.EMPTY);
                if(!stack.isEmpty())tags.addAll(ItemCategories.tags(stack));
            }
        }catch(RuntimeException ignored){}
        tags.add("remembertories:classified");
        tags.add("remembertories:ranked");
        return new ItemSpec(item.id(),item.encoded(),item.components(),List.copyOf(tags));
    }
}
