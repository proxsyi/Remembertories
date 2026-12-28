package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

final class CombatDisplayAction implements Runnable {
    private static final Map<Button,Button> DISPLAYS=new WeakHashMap<>();
    private Button button;
    static String label(){return "Combat Timer: "+(CombatHudSettings.shown()?"ON":"OFF");}
    void bind(Button combat,Button display){button=display;DISPLAYS.put(combat,display);refresh(combat);}
    static void refresh(Button combat){
        var display=DISPLAYS.get(combat);if(display==null)return;
        var client=Minecraft.getInstance();
        boolean survival=client.gameMode!=null&&client.gameMode.getPlayerMode()==GameType.SURVIVAL;
        display.active=CombatSettings.mode().enabled(survival);
        UiTips.set(display,"ON: Show the remaining combat time over your XP bar.\nOFF: Hide the timer without changing the sorting pause."
            +(display.active?"":"\n? Unavailable while PvP sorting pause is disabled."));
    }
    @Override public void run(){button.setMessage(Component.literal(CombatHudSettings.toggle()?label():"Could not save"));}
}
