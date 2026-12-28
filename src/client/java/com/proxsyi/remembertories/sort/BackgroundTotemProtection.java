package com.proxsyi.remembertories.sort;
import com.proxsyi.remembertories.model.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import java.util.*;
final class BackgroundTotemProtection {
    static Optional<SlotPlanner.Swap> next(InventoryPreferences preferences,List<ItemSpec> items,LocalPlayer player,boolean manual){
        if(manual||!AutoTotemSettings.blocked())return SlotPlanner.next(preferences,items);
        return SlotPlanningPolicy.next(preferences,items,(source,target)->{
            // Any item carrying Minecraft's death-protection component qualifies,
            // including custom or modded resurrection items. Check both swap directions.
            if(source==target)return true;
            int offhand=InventoryPreferences.OFFHAND;
            if(target==offhand)return !InventoryView.stack(player,source).has(DataComponents.DEATH_PROTECTION);
            if(source==offhand)return !InventoryView.stack(player,target).has(DataComponents.DEATH_PROTECTION);
            return true;
        });
    }
}
