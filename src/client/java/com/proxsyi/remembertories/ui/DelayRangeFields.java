package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.InventoryPreferences;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Numeric preference input shared by the settings interfaces. */
final class DelayRangeFields {
    final EditBox min,max;
    DelayRangeFields(Font font,InventoryPreferences p){
        min=number(font,"Min ticks",p.delayMinTicks());
        max=number(font,"Max ticks",p.delayMaxTicks());
    }
    private static EditBox number(Font font,String label,int ticks){
        var box=new EditBox(font,0,0,50,20,Component.literal(label));
        box.setHint(Component.literal(label));box.setMaxLength(2);box.setValue(Integer.toString(ticks));
        UiTips.set(box,label+" (2–40 ticks). Use equal values for a fixed delay.");
        return box;
    }
    boolean apply(InventoryPreferences p){
        try{
            int lo=Integer.parseInt(min.getValue().trim()),hi=Integer.parseInt(max.getValue().trim());
            if(lo<2||hi>40||lo>hi)return false;
            p.setDelayRange(lo,hi);return true;
        }catch(NumberFormatException e){return false;}
    }
}
