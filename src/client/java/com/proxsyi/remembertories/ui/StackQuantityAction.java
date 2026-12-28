package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.StackQuantitySettings;
import net.fabricmc.loader.api.FabricLoader;
final class StackQuantityAction implements Runnable {
    private final Runnable refresh;
    StackQuantityAction(Runnable refresh){this.refresh=refresh;}
    static String label(){
        StackQuantitySettings.configure(FabricLoader.getInstance().getConfigDir().resolve("remembertories-stack-counts.txt"));
        return "Match Saved Counts: "+(StackQuantitySettings.exact()?"ON":"OFF");
    }
    public void run(){if(StackQuantitySettings.setExact(!StackQuantitySettings.exact()))refresh.run();}
}
