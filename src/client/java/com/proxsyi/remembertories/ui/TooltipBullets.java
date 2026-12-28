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
        var result=Component.empty();
        boolean first=true;
        for(String line:lines){
            if(line.startsWith("? "))continue;
            if(!first)result.append("\n");
            int colon=line.indexOf(':');
            if(colon>0&&colon<=40&&!line.substring(0,colon).matches(".*[.!?].*")){
                result.append(Component.literal(line.substring(0,colon+1)).withStyle(ChatFormatting.BOLD));
                result.append(Component.literal(line.substring(colon+1)));
            }else result.append(Component.literal(line));
            first=false;
        }
        boolean footer=false;
        for(String line:lines){
            if(!line.startsWith("? "))continue;
            if(!footer){if(!first)result.append("\n\n");}
            else result.append("\n");
            result.append(Component.literal(line).withColor(0x66AAFF));footer=true;
        }
        if(java.util.Arrays.asList(tags).contains(Tag.CHEAT_WARNING)){
            if(footer)result.append("\n");else if(!first)result.append("\n\n");
            result.append(Component.literal("! "+CHEAT_WARNING).withStyle(ChatFormatting.RED));
        }
        return result;
    }
}
