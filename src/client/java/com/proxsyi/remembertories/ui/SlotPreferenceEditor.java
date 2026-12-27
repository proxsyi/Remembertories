package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.model.*;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

/** Edit a single destination slot and its ordered preferred items. */
final class SlotPreferenceEditor {
    private static final Map<Screen,Draft> DRAFTS=new WeakHashMap<>();
    private static final class Draft {
        int slot=-1;
        final List<ItemSpec> items=new ArrayList<>();
    }
    static void start(Screen s){DRAFTS.put(s,new Draft());}
    static void select(Screen screen,InventoryPreferences p,int slot){
        var d=DRAFTS.computeIfAbsent(screen,s->new Draft());d.slot=slot;d.items.clear();
        for(var rule:p.rules)if(rule.slots().contains(slot)&&rule.condition()==InventoryPreferences.Condition.ALWAYS)
            if(d.items.size()<4&&d.items.stream().noneMatch(x->x.match(rule.item())==100_000))d.items.add(rule.item());
    }
    static int slot(Screen s){var d=DRAFTS.get(s);return d==null?-1:d.slot;}
    static List<ItemSpec> items(Screen s){var d=DRAFTS.get(s);return d==null?List.of():List.copyOf(d.items);}
    static boolean toggle(Screen s,ItemSpec item){
        var d=DRAFTS.get(s);if(d==null||item.empty())return false;
        for(int i=0;i<d.items.size();i++)if(d.items.get(i).match(item)==100_000){d.items.remove(i);return true;}
        if(d.items.size()>=4)return false;
        d.items.add(item);return true;
    }
    static boolean apply(Screen s,InventoryPreferences p){
        var d=DRAFTS.get(s);if(d==null||d.slot<0)return false;
        int at=-1;
        var result=new ArrayList<InventoryPreferences.Rule>();
        for(var rule:p.rules){
            if(rule.condition()!=InventoryPreferences.Condition.ALWAYS||!rule.slots().contains(d.slot)){result.add(rule);continue;}
            if(at<0)at=result.size();
            var other=new ArrayList<>(rule.slots());other.remove(Integer.valueOf(d.slot));
            if(!other.isEmpty())result.add(new InventoryPreferences.Rule(rule.item(),rule.condition(),rule.trigger(),other));
        }
        if(result.size()+d.items.size()>100)return false;
        if(at<0)at=0;
        for(var item:d.items)result.add(at++,new InventoryPreferences.Rule(item,InventoryPreferences.Condition.ALWAYS,"",List.of(d.slot)));
        p.rules=result;DRAFTS.remove(s);return true;
    }
}
