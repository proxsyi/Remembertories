package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.AutoTotemSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
final class AutoTotemAction implements Runnable {
    private Button button;private final Runnable reset;
    AutoTotemAction(Runnable reset){this.reset=reset;}
    void bind(Button b){button=b;}
    static String label(){return "Block auto-totem: "+(AutoTotemSettings.blocked()?"ON":"OFF");}
    @Override public void run(){
        if(AutoTotemSettings.toggle()){button.setMessage(Component.literal(label()));reset.run();}
        else button.setMessage(Component.literal("Could not save"));
    }
}
