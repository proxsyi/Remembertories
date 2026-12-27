package com.proxsyi.remembertories.ui;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import java.time.Duration;

final class UiTips {
    static void set(AbstractWidget widget,String text){
        widget.setTooltip(Tooltip.create(Component.literal(text)));
        widget.setTooltipDelay(Duration.ofSeconds(1));
    }
    static void delay(AbstractWidget widget){widget.setTooltipDelay(Duration.ofSeconds(1));}
    static void settings(Button b,String label){
        String text=switch(label){
            case "‹"->"Previous saved entry.";
            case "›"->"Next saved entry.";
            case "↑"->"Move this entry to a higher priority.";
            case "↓"->"Move this entry to a lower priority.";
            case "✓"->"Save the edited value.";
            case "×"->"Close the settings panel.";
            case "Remove"->"Delete this saved inventory.";
            case "Remove rule"->"Delete the selected preferred-slot rule.";
            case "Preview"->"Show this inventory's remembered slots.";
            case "Use held"->"Use the exact item in your main hand.";
            case "Always"->"Use this rule regardless of inventory contents.";
            case "If present"->"Only use this rule when its condition item is present.";
            case "If absent"->"Only use this rule when its condition item is absent.";
            case "−"->"Decrease the delay between sorting actions.";
            case "+"->"Increase the delay between sorting actions.";
            case "Enabled","Disabled"->"Include or exclude this inventory from sorting.";
            case "Instant","Auto (instant)","Delayed"->"Change automatic sorting speed.";
            default->{
                if(label.startsWith("Sorting:"))yield "Turn automatic inventory sorting on or off.";
                if(label.startsWith("Ghosts:"))yield "Show or hide remembered item icons.";
                if(label.contains("drop:"))yield "Opt in to dropping items outside active saved inventories.";
                if(label.endsWith("profile"))yield "Switch between global and current world/server preferences.";
                if(label.endsWith("ticks"))yield "Current delay between automatic clicks.";
                yield "Select this saved entry.";
            }
        };
        set(b,text);
    }
}
