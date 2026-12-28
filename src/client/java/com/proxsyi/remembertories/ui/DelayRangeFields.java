package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.InventoryPreferences;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Numeric millisecond range. Valid values are applied as they're entered. */
final class DelayRangeFields {
    final EditBox min,max;
    DelayRangeFields(Font font,InventoryPreferences p,Runnable changed){
        min=number(font,"Min ms",p.delayMinMs());
        max=number(font,"Max ms",p.delayMaxMs());
        min.setResponder(value->numeric(min,value,changed));max.setResponder(value->numeric(max,value,changed));
    }
    private static EditBox number(Font font,String label,int millis){
        var box=new EditBox(font,0,0,50,20,Component.literal(label));
        box.setHint(Component.literal(label));box.setMaxLength(5);
        box.setValue(Integer.toString(millis));
        UiTips.set(box,"Set "+label.toLowerCase(java.util.Locale.ROOT)+" (ms).");
        return box;
    }
    private static void numeric(EditBox field,String value,Runnable changed){
        String clean=value.replaceAll("[^0-9]","");
        if(!value.equals(clean)){field.setValue(clean);return;}
        changed.run();
    }
    boolean apply(InventoryPreferences p){
        try{
            int lo=Integer.parseInt(min.getValue()),hi=Integer.parseInt(max.getValue());
            if(lo<0||hi>InventoryPreferences.MAX_DELAY_MS||lo>hi)return false;
            p.setDelayRange(lo,hi);return true;
        }catch(NumberFormatException e){return false;}
    }
}
