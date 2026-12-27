package com.proxsyi.remembertories.model;

import java.util.*;
import static com.proxsyi.remembertories.model.InventoryPreferences.SLOT_COUNT;

/** Item identifiers are opaque registry IDs, not a fixed list of vanilla items. */
public final class SlotPlanner {
    private SlotPlanner() {}
    public record Swap(int source, int target) {}

    public static Map<Integer, ItemSpec> targets(InventoryPreferences preferences, List<String> inventory) {
        if (inventory.size() != SLOT_COUNT) throw new IllegalArgumentException("Invalid inventory");
        Map<Integer, ItemSpec> result = new LinkedHashMap<>();
        for (var rule : preferences.rules) {
            if (rule.applies(inventory))
                for (int slot : rule.slots()) if (!preferences.lockedSlots.contains(slot))
                    result.putIfAbsent(slot, rule.item());
        }
        for (var layout : preferences.layouts) {
            if (!layout.enabled()) continue;
            for (int slot = 0; slot < SLOT_COUNT; slot++) {
                ItemSpec item = layout.slots().get(slot);
                if (!item.empty() && !preferences.lockedSlots.contains(slot))
                    result.putIfAbsent(slot, item);
            }
        }
        return Collections.unmodifiableMap(result);
    }

    public static Optional<Swap> next(InventoryPreferences preferences, List<ItemSpec> inventory) {
        var targets = AvailableTargets.resolve(preferences, inventory);
        Set<Integer> protectedSlots = new HashSet<>(preferences.lockedSlots);
        for (var target : targets.entrySet()) {
            int slot = target.getKey();
            ItemSpec item = target.getValue();
            int best = item.match(inventory.get(slot)), source = -1;
            for (int candidate = 0; candidate < SLOT_COUNT; candidate++) {
                if (candidate == slot || protectedSlots.contains(candidate)) continue;
                int score = item.match(inventory.get(candidate));
                if (score > best || (score == best && source >= 0 &&
                        targets.containsKey(source) && !targets.containsKey(candidate))) {
                    best = score; source = candidate;
                }
            }
            if (source >= 0) return Optional.of(new Swap(source, slot));
            if (best > 0) protectedSlots.add(slot);
        }
        return Optional.empty();
    }
}
