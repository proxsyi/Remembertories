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
            for (int slot = 0; slot < layout.slots().size(); slot++) {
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
        Set<Integer> preferredSlots=new HashSet<>();
        var ids=inventory.stream().map(ItemSpec::id).toList();
        for(var rule:preferences.rules)if(rule.applies(ids))for(int slot:rule.slots()){
            var selected=targets.get(slot);
            if(selected!=null&&selected.equals(rule.item()))preferredSlots.add(slot);
        }
        for (var target : targets.entrySet()) {
            int slot = target.getKey();
            ItemSpec item = target.getValue();
            int best = TypeSort.score(item,inventory.get(slot),slot), source = -1;
            for (int candidate = 0; candidate < inventory.size(); candidate++) {
                if (candidate == slot || inventory.get(candidate).incomplete() || inventory.get(slot).incomplete() || protectedSlots.contains(candidate) || (candidate>=37 && !targets.containsKey(candidate))) continue;
                int score = TypeSort.score(item,inventory.get(candidate),slot);
                var ownTarget=targets.get(candidate);
                // A preferred destination is allowed to refill from a lower-priority saved location.
                if (!preferredSlots.contains(slot) && ownTarget!=null && TypeSort.score(ownTarget,inventory.get(candidate),candidate)>=score && score>0) continue;
                if (candidate>=37 && !inventory.get(slot).empty() && TypeSort.score(inventory.get(candidate),inventory.get(slot),candidate)==0) continue;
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
