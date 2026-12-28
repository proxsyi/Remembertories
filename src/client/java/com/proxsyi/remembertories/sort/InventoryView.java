package com.proxsyi.remembertories.sort;

import java.util.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.proxsyi.remembertories.model.ItemSpec;
import static com.proxsyi.remembertories.model.InventoryPreferences.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InventoryView {
    private InventoryView() {}

    public static List<String> ids(LocalPlayer player) {
        var result = new ArrayList<String>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = stack(player,i);
            result.add(stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        return result;
    }

    public static ItemSpec spec(LocalPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return ItemSpec.EMPTY;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String encoded = "";
        Map<String,String> components = new TreeMap<>();
        try {
            var ops=player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var json=ItemStack.CODEC.encodeStart(ops,stack.copyWithCount(1)).result().orElse(null);
            if (json != null && json.isJsonObject()) {
                String full=json.toString();
                if(full.length()<=131_072){
                encoded=full;
                var c=json.getAsJsonObject().get("components");
                if(c!=null&&c.isJsonObject()) for (var e:c.getAsJsonObject().entrySet())
                    components.put(e.getKey(),e.getValue().toString());
                }
            }
        } catch (RuntimeException ignored) { /* Retain the registry identity when a component is unavailable. */ }
        var tags=new TreeSet<>(stack.typeHolder().tags().map(t->t.location().toString()).sorted().toList());
        tags.addAll(ItemCategories.tags(stack));
        tags.add("remembertories:count/"+stack.getCount());
        tags.add("remembertories:capacity/"+stack.getMaxStackSize());
        if(encoded.isBlank())tags.add("remembertories:incomplete-data");
        return new ItemSpec(id,encoded,components,List.copyOf(tags));
    }

    public static List<ItemSpec> remember(LocalPlayer player) {
        var cache=new SnapshotCache();
        return cache.read(player);
    }

    public static final class SnapshotCache {
        private final ItemStack[] snapshots=new ItemStack[37]; // retained solely for live replacement compatibility
        private final ItemSpec[] specs=new ItemSpec[37]; // ExpandedSnapshot owns current cache
        private LocalPlayer owner;
        public List<ItemSpec> read(LocalPlayer player) {
            return ExpandedSnapshot.read(this,player);
        }
    }

    public static int actualIndex(int logical) { return logical==OFFHAND?Inventory.SLOT_OFFHAND:logical>OFFHAND?logical-1:logical; }
    public static ItemStack stack(LocalPlayer player, int logical) { return player.getInventory().getItem(actualIndex(logical)); }

    /** Fresh, bounded mapping for one draw/click; ambiguous slots remain unavailable. */
    public static Slot[] slots(LocalPlayer player){
        var result=new Slot[SLOT_COUNT];
        var ambiguous=new boolean[SLOT_COUNT];
        for(var slot:player.inventoryMenu.slots){
            if(slot.container!=player.getInventory())continue;
            int raw=slot.getContainerSlot();
            int index=raw==Inventory.SLOT_OFFHAND?OFFHAND:raw>=36&&raw<40?raw+1:raw>=0&&raw<36?raw:-1;
            if(index<0||index>=SLOT_COUNT||ambiguous[index])continue;
            if(result[index]!=null){result[index]=null;ambiguous[index]=true;}
            else result[index]=slot;
        }
        return result;
    }
    public static Slot slot(LocalPlayer player, int index) {
        if (index < 0 || index >= SLOT_COUNT) return null;
        Slot found = null;
        for (Slot slot : player.inventoryMenu.slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() == actualIndex(index)) {
                if (found != null) return null; // Ambiguous modded inventory mapping.
                found = slot;
            }
        }
        return found;
    }
}
