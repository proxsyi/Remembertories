package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.*;
import net.minecraft.client.Minecraft;

/** Surplus must never be used as a move source, destination or cycle member. */
final class DropAwarePlanning {
    static InventoryPreferences effective(BackgroundSorter sorter,Minecraft client,PreferenceStore store,List<ItemSpec> inventory){
        var recovery=DeathRecovery.preferences(client,store,SortNowKey.active(sorter));
        if(recovery!=null)return ManualOverrides.effective(sorter,recovery);
        var p=ManualOverrides.effective(sorter,store.get());
        KitSelection.selected(store,inventory);
        if(DeathRecovery.hasItems(client,store)||!DropPreferences.enabled(client,store))return p;
        var blocked=QuantityDropPolicy.surplus(true,p,inventory,p.lockedSlots);
        if(blocked.isEmpty())return p;
        var safe=new InventoryPreferences();
        safe.layouts=p.layouts;safe.rules=p.rules;
        safe.lockedSlots=new HashSet<>(p.lockedSlots);
        for(var excess:blocked)safe.lockedSlots.add(excess.slot());
        return safe;
    }
}
