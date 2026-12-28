package com.proxsyi.remembertories.model;
import java.util.*;
/** Pure allowlist: an enabled saved loadout is required before any automatic drop. */
public final class DropPolicy {
    private DropPolicy() {}
    public static List<Integer> extras(boolean enabled, InventoryPreferences p,
                                       List<ItemSpec> inventory, Set<Integer> protectedSlots){
        return QuantityDropPolicy.extras(enabled,p,inventory,protectedSlots);
    }
}
