package com.proxsyi.remembertories.ui;

import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.InventoryView;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.nio.file.*;
import java.util.*;

final class SlotPreferenceDisplay {
    private static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("remembertories-hover.txt");
    private static boolean hover=read();
    private static LocalPlayer owner;
    private static final Map<ItemSpec,ItemStack> ICONS=new WeakHashMap<>();
    private record RuleCache(List<InventoryPreferences.Rule> rules,Map<Integer,List<ItemSpec>> bySlot){}
    private static final Map<InventoryPreferences,RuleCache> RULES=new WeakHashMap<>();
    private static Map<Integer,List<ItemSpec>> savedRules(InventoryPreferences prefs){
        var cache=RULES.get(prefs);
        if(cache!=null&&cache.rules().equals(prefs.rules))return cache.bySlot();
        var bySlot=new LinkedHashMap<Integer,List<ItemSpec>>();
        for(var r:prefs.rules)for(int slot:r.slots()){
            var items=bySlot.computeIfAbsent(slot,k->new ArrayList<>());
            if(items.size()<4&&items.stream().noneMatch(item->item.match(r.item())==100_000))items.add(r.item());
        }
        bySlot.replaceAll((slot,items)->List.copyOf(items));
        var result=Collections.unmodifiableMap(bySlot);
        RULES.put(prefs,new RuleCache(List.copyOf(prefs.rules),result));return result;
    }
    private static boolean read(){try{return !Files.exists(CONFIG)||!Files.readString(CONFIG).trim().equals("false");}catch(Exception e){return true;}}
    static void setting(Screen screen,List<AbstractWidget> widgets,List<int[]> positions){
        var button=Button.builder(Component.literal("Hover hints: "+(HoverSettings.enabled()?"ON":"OFF")),b->{
            HoverSettings.toggle();
            b.setMessage(Component.literal("Hover hints: "+(HoverSettings.enabled()?"ON":"OFF")));
        }).bounds(0,0,100,20).build();
        UiTips.set(button,"Show a larger preferred-item panel when hovering a slot.");
        widgets.add(button);positions.add(new int[]{0,180,100,20});Screens.getWidgets(screen).add(button);
    }
    static void attach(Screen screen,PreferenceStore store){
        ScreenEvents.afterExtract(screen).register((s,g,x,y,d)->render(s,store,g,x,y));
    }
    private static ItemStack icon(LocalPlayer player,ItemSpec spec){
        if(owner!=player){owner=player;ICONS.clear();}
        return ICONS.computeIfAbsent(spec,k->{
            var result=Ghosts.resolve(k.id());
            try{if(!k.encoded().isEmpty())result=ItemStack.CODEC.parse(player.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(k.encoded())).result().orElse(result);}catch(RuntimeException ignored){}
            return result;
        });
    }
    private static void render(Screen screen,PreferenceStore store,GuiGraphicsExtractor g,int mx,int my){
        var player=Minecraft.getInstance().player;if(player==null||EmptySlotGhosts.preview(screen)){PreferenceContextActions.clear(screen);return;}
        var geo=(ContainerScreenAccessor)screen;
        int left=geo.remembertoriesLeft(),top=geo.remembertoriesTop(),draftSlot=SlotPreferenceEditor.slot(screen);
        var bySlot=savedRules(store.get());
        if(draftSlot>=0){bySlot=new LinkedHashMap<>(bySlot);bySlot.put(draftSlot,SlotPreferenceEditor.items(screen));}
        var slots=InventoryView.slots(player);
        List<ItemSpec> hoverItems=null;int hx=0,hy=0,hoverSlot=-1;
        int retained=PreferenceContextActions.retained(screen,mx,my);
        boolean inPopup=PreferenceContextActions.overPopup(screen,mx,my);
        for(var entry:bySlot.entrySet()){
            var items=entry.getValue();if(items.isEmpty())continue;
            var slot=slots[entry.getKey()];if(slot==null)continue;
            int x=left+slot.x,y=top+slot.y;
            g.fill(x,y+12,x+16,y+16,0xDB342B16);
            for(int i=0;i<items.size();i++){
                g.pose().pushMatrix();g.pose().translate(x+i*4,y+12);g.pose().scale(.25f,.25f);
                g.fakeItem(icon(player,items.get(i)),0,0);g.pose().popMatrix();
            }
            if(!slot.getItem().isEmpty())g.itemDecorations(Minecraft.getInstance().font,slot.getItem(),x,y);
            if(HoverSettings.enabled()&&((!inPopup&&mx>=x&&mx<x+16&&my>=y&&my<y+16)||(hoverSlot<0&&retained==entry.getKey()))){
                hoverItems=items;hx=x;hy=y;hoverSlot=entry.getKey();
            }
        }
        if(hoverItems==null){PreferenceContextActions.clear(screen);return;}
        int w=hoverItems.size()*18+4;
        int x=Math.clamp(hx+8-w/2,1,Math.max(1,screen.width-w-1)),y=hy-25;
        if(y<1)y=hy+19;
        PreferenceContextActions.show(screen,hoverSlot,x,y,w,hx,hy,hoverItems);
        g.nextStratum();
        g.fill(x-1,y-1,x+w+1,y+22,0xFF181818);
        g.fill(x,y,x+w,y+21,0xFFC6C6C6);
        for(int i=0;i<hoverItems.size();i++){
            int sx=x+2+i*18,sy=y+2;
            g.fill(sx,sy,sx+17,sy+17,0xFF777777);
            g.fill(sx,sy,sx+17,sy+1,0xFF3C3C3C);g.fill(sx,sy,sx+1,sy+17,0xFF3C3C3C);
            g.fill(sx,sy+16,sx+17,sy+17,0xFFF0F0F0);g.fill(sx+16,sy,sx+17,sy+17,0xFFF0F0F0);
            g.fakeItem(icon(player,hoverItems.get(i)),sx,sy);
        }
    }
}
