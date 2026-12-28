package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.model.TooltipText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
public final class TooltipBullets {
    public enum Tag { CHEAT_WARNING }
    private static final String CHEAT_WARNING="Changing this setting may be considered cheating.";
    private TooltipBullets(){}
    public static Component format(String help,Tag... tags){
        var lines=TooltipText.bullets(help);
        var result=Component.literal(String.join("\n",lines));
        if(java.util.Arrays.asList(tags).contains(Tag.CHEAT_WARNING)){
            if(!lines.isEmpty())result.append("\n");
            result.append(Component.literal("! "+CHEAT_WARNING).withStyle(ChatFormatting.RED));
        }
        return result;
    }
}
