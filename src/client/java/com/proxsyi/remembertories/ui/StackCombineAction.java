package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.StackCombineSettings;
import net.fabricmc.loader.api.FabricLoader;
final class StackCombineAction implements Runnable {
    private final Runnable refresh;
    StackCombineAction(Runnable refresh){this.refresh=refresh;}
    static String label(){
        StackCombineSettings.configure(FabricLoader.getInstance().getConfigDir().resolve("remembertories-combine-stacks.txt"));
        return "Combine Stacks: "+(StackCombineSettings.enabled()?"ON":"OFF");
    }
    public void run(){if(StackCombineSettings.setEnabled(!StackCombineSettings.enabled()))refresh.run();}
}
