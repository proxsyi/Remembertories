package com.proxsyi.remembertories;

import com.proxsyi.remembertories.mixin.ContainerScreenAccessor;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.*;
import com.proxsyi.remembertories.ui.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class RemembertoriesClient implements ClientModInitializer {
    private final PreferenceStore store = new PreferenceStore();
    private final BackgroundSorter sorter = new BackgroundSorter(store);
    private int preview = -1; // Combined view, then each saved layout in priority order.

    public void cycle(int delta) {
        var layouts=store.get().layouts;
        int count=layouts.size();
        if(count==0)return;
        int current=KitSelection.auto()?-1:KitSelection.current(store);
        int next=Math.floorMod(current+1+delta,count+1)-1;
        if(next<0)KitSelection.selectAuto();else KitSelection.select(layouts.get(next).name());
        preview(next);sorter.reset();
    }

    public void preview(int index){ preview=index; PreviewEditor.select(this,index); if(index<0)PreviewMode.set(this,false); }

    public String previewTitle() {
        var layouts = store.get().layouts;
        if (preview >= layouts.size()) preview = -1;
        if(preview<0&&!layouts.isEmpty())preview=0;
        return preview == -1 ? "" : layouts.get(preview).name();
    }

    @Override
    public void onInitializeClient() {
        PresentationMode.install();
        store.load();
        ModMenuAccess.bind(store,sorter);
        SortNowKey.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (store.updateContext(client)) { preview=-1; PreviewMode.set(this,false); sorter.reset(); }
            ModMenuAccess.bind(store,sorter);
            sorter.tick(client);
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen) || client.player == null) return;
            if(PresentationMode.active()){SortNowKey.attach(screen,this,sorter);return;}
            var geometry = (ContainerScreenAccessor) screen;
            int left = geometry.remembertoriesLeft();
            int top = geometry.remembertoriesTop();
            int right = left + geometry.remembertoriesWidth();
            int bottom=0;
            for(var slot:InventoryView.slots(client.player)){
                if(slot!=null)bottom=Math.max(bottom,slot.y+16);
            }
            int buttonY=Math.clamp(top+bottom+5,0,Math.max(0,height-20));
            int menuX = Math.clamp(left, 0, Math.max(0, width - 176));
            var widgets = Screens.getWidgets(screen);
            int firstIndex=widgets.size();
            widgets.add(Button.builder(Component.literal("Save Profile"), b ->
                InventoryControls.save(client,screen,this))
                .bounds(menuX, buttonY, 84, 20).build());
            widgets.add(Button.builder(Component.literal("Saved inventories"), b ->
                InventoryControls.toggle(client,screen,this))
                .bounds(menuX + 86, buttonY, 90, 20).build());
            {
                widgets.add(Button.builder(Component.literal("‹"), b -> cycle(-1))
                    .bounds(Math.max(0,left-22),top+Math.max(0,bottom-48),20,20).build());
                widgets.add(Button.builder(Component.literal("›"), b -> cycle(1))
                    .bounds(Math.min(Math.max(0,width-20),right+2),top+Math.max(0,bottom-48),20,20).build());
            }

            InventoryControls.attach(client,screen,this,store,sorter,firstIndex);
            InventoryRendering.attach(screen);
            EmptySlotGhosts.attach(screen);
            PreviewOverlay.attach(screen);
            PreviewInput.attach(screen,this);
            var lastLayout=new InventoryPreferences.Layout[1];
            var lastItems=new java.util.concurrent.atomic.AtomicReference<Map<Integer,ItemSpec>>(Map.of());
            ScreenEvents.afterBackground(screen).register((current, graphics, mouseX, mouseY, delta) -> {
                if (client.player == null) { PreviewOverlay.clear(current); EmptySlotGhosts.clear(current); return; }
                int shown=PreviewMode.active(this)?preview:KitSelection.current(store);
                if(shown<0||shown>=store.get().layouts.size())shown=-1;
                String title=shown<0?"":store.get().layouts.get(shown).name()+"  ("+(shown+1)+"/"+store.get().layouts.size()+")";
                if ((!store.get().ghosts && !PreviewMode.active(this)) || shown<0) { PreviewOverlay.clear(current); EmptySlotGhosts.clear(current); return; }
                var remembered=store.get().layouts.get(shown);
                if(lastLayout[0]!=remembered){
                    var updated=new LinkedHashMap<Integer,ItemSpec>();
                    for(int i=0;i<remembered.slots().size();i++)if(!remembered.slots().get(i).empty())updated.put(i,remembered.slots().get(i));
                    lastItems.set(Collections.unmodifiableMap(updated));lastLayout[0]=remembered;
                }
                Map<Integer,ItemSpec> layout=lastItems.get();
                int actualLeft = geometry.remembertoriesLeft(), actualTop = geometry.remembertoriesTop();
                if(PreviewMode.active(this)) PreviewOverlay.update(current,actualLeft,actualTop,geometry.remembertoriesWidth(),title,layout,client.player);
                else PreviewOverlay.clear(current);
                EmptySlotGhosts.update(current,layout,PreviewMode.active(this));
                if(PreviewMode.active(this))return;
                var slots=InventoryView.slots(client.player);
                for (var entry : layout.entrySet()) {
                    var slot = slots[entry.getKey()];
                    if (slot == null || (slot.getItem().isEmpty()&&slot.getNoItemIcon()!=null)) continue;
                    PreviewPulse.draw(graphics, entry.getValue(), actualLeft + slot.x, actualTop + slot.y,PreviewMode.active(this));
                }
                graphics.nextStratum();
            });
        });
    }
}
