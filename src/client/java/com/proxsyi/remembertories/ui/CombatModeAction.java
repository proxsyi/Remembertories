package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.CombatSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
final class CombatModeAction implements Runnable {
    private Button button;
    void bind(Button button){this.button=button;}
    static String label(){return switch(CombatSettings.mode()){
        case ON,EXCEPT_SURVIVAL->"PvP Sorting Pause: ON";case OFF->"PvP Sorting Pause: OFF";
    };}
    @Override public void run(){
        if(CombatSettings.cycle()){button.setMessage(Component.literal(label()));CombatDisplayAction.refresh(button);}
        else button.setMessage(Component.literal("Could not save"));
    }
}
