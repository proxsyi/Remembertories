package com.proxsyi.remembertories.ui;

import java.util.ArrayList;
import com.proxsyi.remembertories.model.*;

/** Migrates previously disabled profiles when the existing live session opens the profile panel. */
final class SavedProfileActivation {
    private SavedProfileActivation(){}
    static void ensure(PreferenceStore store){
        if(store.unavailable())return;
        var p=store.get();if(p.layouts.stream().allMatch(InventoryPreferences.Layout::enabled))return;
        var prior=new ArrayList<>(p.layouts);
        for(int i=0;i<p.layouts.size();i++){var l=p.layouts.get(i);if(!l.enabled())p.layouts.set(i,new InventoryPreferences.Layout(l.name(),l.slots(),true));}
        if(!store.save()){p.layouts.clear();p.layouts.addAll(prior);}
    }
}
