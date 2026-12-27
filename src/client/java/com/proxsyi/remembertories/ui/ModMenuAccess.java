package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.PreferenceStore;
import com.proxsyi.remembertories.sort.BackgroundSorter;

public final class ModMenuAccess {
    private static PreferenceStore store;
    private static BackgroundSorter sorter;
    public static void bind(PreferenceStore s,BackgroundSorter b){store=s;sorter=b;}
    public static PreferenceStore store(){return store;}
    public static BackgroundSorter sorter(){return sorter;}
}
