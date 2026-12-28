package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.*;
final class KitCycle {
    static void next(PreferenceStore store){
        var names=store.get().layouts.stream().filter(InventoryPreferences.Layout::enabled).map(InventoryPreferences.Layout::name).toList();
        int i=KitSelection.auto()?-1:names.indexOf(KitSelection.selectedName());
        if(i+1>=names.size())KitSelection.selectAuto();else KitSelection.select(names.get(i+1));
    }
}
