package com.proxsyi.remembertories.sort;
import java.util.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.proxsyi.remembertories.model.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
final class TypeSortUpgrade {
    private static boolean configured;
    private static final Map<InventoryPreferences,Scan> SCANS=new WeakHashMap<>();
    private static final class Scan {
        InventoryPreferences.Layout[] layouts=new InventoryPreferences.Layout[0];
        InventoryPreferences.Rule[] rules=new InventoryPreferences.Rule[0];
    }
    static void scope(Minecraft client,PreferenceStore store){KitSelection.scope(store.scopeKey());}
    static boolean migrate(LocalPlayer player, InventoryPreferences p){
        StackCombineSettings.configure(FabricLoader.getInstance().getConfigDir().resolve("remembertories-combine-stacks.txt"));
        StackQuantitySettings.configure(FabricLoader.getInstance().getConfigDir().resolve("remembertories-stack-counts.txt"));
        if(!configured){
            var path=FabricLoader.getInstance().getConfigDir();
            TypeSort.configure(path.resolve("remembertories-types.txt"));
            KitSelection.configure(path.resolve("remembertories-kit.txt"));
            configured=true;
        }
        if(player==null)return false;
        var scan=SCANS.computeIfAbsent(p,k->new Scan());
        if(scan.layouts.length!=p.layouts.size())scan.layouts=new InventoryPreferences.Layout[p.layouts.size()];
        if(scan.rules.length!=p.rules.size())scan.rules=new InventoryPreferences.Rule[p.rules.size()];
        boolean changed=false;
        for(int j=0;j<p.layouts.size();j++){
            var layout=p.layouts.get(j);
            if(scan.layouts[j]==layout)continue;
            ArrayList<ItemSpec> slots=null;
            var originalSlots=layout.slots();
            if(originalSlots.size()<InventoryPreferences.SLOT_COUNT){
                slots=new ArrayList<>(originalSlots);
                while(slots.size()<InventoryPreferences.SLOT_COUNT)slots.add(ItemSpec.EMPTY);
            }
            for(int i=0;i<originalSlots.size();i++){
                var original=originalSlots.get(i);
                var next=classify(player,original);
                if(!next.equals(original)){
                    if(slots==null)slots=new ArrayList<>(originalSlots);
                    slots.set(i,next);
                }
            }
            if(slots!=null){
                layout=new InventoryPreferences.Layout(layout.name(),slots,layout.enabled());
                p.layouts.set(j,layout);changed=true;
            }
            scan.layouts[j]=layout;
        }
        for(int i=0;i<p.rules.size();i++){
            var rule=p.rules.get(i);
            if(scan.rules[i]==rule)continue;
            var next=classify(player,rule.item());
            if(!next.equals(rule.item())){
                rule=new InventoryPreferences.Rule(next,rule.condition(),rule.trigger(),rule.slots());
                p.rules.set(i,rule);changed=true;
            }
            scan.rules[i]=rule;
        }
        return changed;
    }
    private static ItemSpec classify(LocalPlayer player,ItemSpec item){
        if(item.empty()||TypeSort.isSelector(item)||item.tags().contains("remembertories:ranked"))return item;
        var tags=new TreeSet<>(item.tags());
        try{
            if(!item.encoded().isBlank()){
                var ops=player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
                var stack=ItemStack.CODEC.parse(ops,JsonParser.parseString(item.encoded())).result().orElse(ItemStack.EMPTY);
                if(!stack.isEmpty())tags.addAll(ItemCategories.tags(stack));
            }
        }catch(RuntimeException ignored){}
        tags.add("remembertories:classified");
        tags.add("remembertories:ranked");
        return new ItemSpec(item.id(),item.encoded(),item.components(),List.copyOf(tags));
    }
}
