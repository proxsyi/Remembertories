package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.CombatSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
final class CombatModeAction implements Runnable {
    private Button button;
    void bind(Button button){this.button=button;}
    static String label(){return switch(CombatSettings.mode()){
        case ON->"PvP pause: ON";case EXCEPT_SURVIVAL->"PvP pause: No survival";case OFF->"PvP pause: OFF";
    };}
    @Override public void run(){
        if(CombatSettings.cycle())button.setMessage(Component.literal(label()));
        else button.setMessage(Component.literal("Could not save"));
    }
}
