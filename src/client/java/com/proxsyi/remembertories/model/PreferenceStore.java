package com.proxsyi.remembertories.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class PreferenceStore {
    private static final int MAX_CONFIG_BYTES=8_000_000;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("remembertories.json");
    private static final class Data {
        InventoryPreferences global = new InventoryPreferences();
        Map<String, InventoryPreferences> scoped = new HashMap<>();
        Set<String> useScoped = new HashSet<>();
    }
    private Data data = new Data();
    private String context = "";
    private boolean unavailable;

    public InventoryPreferences get() {
        return usingScope() ? data.scoped.get(context) : data.global;
    }
    public boolean unavailable() { return unavailable; }
    public boolean hasContext() { return !context.isEmpty(); }
    public boolean usingScope() { return hasContext() && data.useScoped.contains(context) && data.scoped.containsKey(context); }
    public String worldKey(){return context;}
    public String scopeKey(){return usingScope()?context:"global";}
    public String scopeLabel(){return usingScope()?"Local saves":"Global saves";}

    public boolean setScope(boolean local) {
        if(!hasContext()||unavailable)return false;
        boolean wasLocal=data.useScoped.contains(context);
        boolean existed=data.scoped.containsKey(context);
        if(local){
            data.scoped.computeIfAbsent(context,k->{
                // Inherit general controls, but do not copy any global inventory rules.
                var copy=gson.fromJson(gson.toJson(data.global),InventoryPreferences.class);
                copy.normalize();copy.layouts.clear();copy.rules.clear();copy.lockedSlots.clear();copy.enabled=false;
                return copy;
            });
            data.useScoped.add(context);
        }else data.useScoped.remove(context);
        if(save())return true;
        if(wasLocal)data.useScoped.add(context);else data.useScoped.remove(context);
        if(!existed)data.scoped.remove(context);
        return false;
    }

    /** Returns true only when the world/server identity changed. Persist a hash, not an address/path. */
    public boolean updateContext(Minecraft client) {
        String key=ScopeIdentity.current(client);
        if(context.equals(key))return false;
        context=key;return true;
    }

    public void load() {
        if (!Files.exists(path)) return;
        try {
            if (Files.size(path) > MAX_CONFIG_BYTES) throw new IOException("Config exceeds size limit");
            var raw=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if(raw.has("global")&&raw.get("global").isJsonObject())migrateDelay(raw.getAsJsonObject("global"));
            if(raw.has("scoped")&&raw.get("scoped").isJsonObject())for(var entry:raw.getAsJsonObject("scoped").entrySet())
                if(entry.getValue().isJsonObject())migrateDelay(entry.getValue().getAsJsonObject());
            var parsed = gson.fromJson(raw, Data.class);
            if (parsed == null || parsed.global == null || parsed.scoped == null || parsed.useScoped == null)
                throw new IOException("Config missing");
            parsed.global.normalize();
            parsed.scoped.values().forEach(InventoryPreferences::normalize);
            data = parsed;
        } catch (Exception e) {
            unavailable = true;
            data.global.enabled = false;
        }
    }

    private static void migrateDelay(JsonObject config){
        // v1 shipped background sorting enabled by default. Upgrades now require opt-in.
        if(!config.has("visibleSort"))config.addProperty("enabled",false);
        if(config.has("delayMinMillis")||!config.has("delayTicks"))return;
        int min=Math.clamp(config.get("delayTicks").getAsInt(),2,40);
        int max=config.has("delayMaxTicks")?config.get("delayMaxTicks").getAsInt():0;
        // Untouched previous defaults adopt the new default range, custom settings survive.
        if(min==5&&(max==0||max==5))return;
        config.addProperty("delayMinMillis",min*50);
        config.addProperty("delayMaxMillis",(max<=0?min:Math.clamp(max,min,40))*50);
    }

    public boolean save() {
        if (unavailable) return false;
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            byte[] serialized=gson.toJson(data).getBytes(StandardCharsets.UTF_8);
            if(serialized.length>MAX_CONFIG_BYTES)return false;
            Files.write(temporary,serialized);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) { return false; }
    }
}
