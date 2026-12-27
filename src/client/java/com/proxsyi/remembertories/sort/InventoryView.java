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
            if (json != null && json.isJsonObject() && json.toString().length() <= 16_384) {
                encoded=json.toString();
                var c=json.getAsJsonObject().get("components");
                if(c!=null&&c.isJsonObject()) for (var e:c.getAsJsonObject().entrySet())
                    components.put(e.getKey(),e.getValue().toString());
            }
        } catch (RuntimeException ignored) { /* Retain the registry identity when a component is unavailable. */ }
        return new ItemSpec(id,encoded,components,stack.typeHolder().tags()
                .map(t->t.location().toString()).sorted().toList());
    }

    public static List<ItemSpec> remember(LocalPlayer player) {
        var cache=new SnapshotCache();
        return cache.read(player);
    }

    public static final class SnapshotCache {
        private final ItemStack[] snapshots=new ItemStack[SLOT_COUNT];
        private final ItemSpec[] specs=new ItemSpec[SLOT_COUNT];
        private LocalPlayer owner;
        public List<ItemSpec> read(LocalPlayer player) {
            if(owner!=player){owner=player;Arrays.fill(snapshots,null);}
            for(int i=0;i<SLOT_COUNT;i++){
                var stack=stack(player,i);
                if(snapshots[i]==null || !ItemStack.isSameItemSameComponents(snapshots[i], stack)){
                    snapshots[i]=stack.copyWithCount(stack.isEmpty()?0:1);
                    specs[i]=spec(player,stack);
                }
            }
            return List.copyOf(Arrays.asList(specs));
        }
    }

    public static int actualIndex(int logical) { return logical==OFFHAND?Inventory.SLOT_OFFHAND:logical; }
    public static ItemStack stack(LocalPlayer player, int logical) { return player.getInventory().getItem(actualIndex(logical)); }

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
