package com.proxsyi.remembertories.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class PreferenceStore {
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

    public void setScope(boolean local) {
        if (!hasContext() || unavailable) return;
        if (local) {
            data.scoped.computeIfAbsent(context, k -> {
                // Start with a copy of global preferences; the user may edit independently.
                var copy = gson.fromJson(gson.toJson(data.global),InventoryPreferences.class);
                copy.normalize();
                return copy;
            });
            data.useScoped.add(context);
        } else data.useScoped.remove(context);
        save();
    }

    /** Returns true only when the world/server identity changed. Persist a hash, not an address/path. */
    public boolean updateContext(Minecraft client) {
        String key = "";
        try {
            if (client.getSingleplayerServer()!=null)
                key="world:"+client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            else if (client.getCurrentServer()!=null)
                key="server:"+client.getCurrentServer().ip.trim().toLowerCase(Locale.ROOT);
            if(!key.isEmpty()) key=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { key=""; }
        if(context.equals(key)) return false;
        context=key;
        return true;
    }

    public void load() {
        if (!Files.exists(path)) return;
        try {
            if (Files.size(path) > 8_000_000) throw new IOException("Config exceeds size limit");
            var parsed = gson.fromJson(Files.readString(path), Data.class);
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

    public boolean save() {
        if (unavailable) return false;
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temporary, gson.toJson(data));
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) { return false; }
    }
}
