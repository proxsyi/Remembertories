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
        int count = store.get().layouts.size();
        if(count>0){preview=Math.floorMod(Math.max(0,preview)+delta,count);PreviewMode.set(this,true);}
    }

    public void preview(int index){ preview=index; PreviewMode.set(this,index>=0); }

    public String previewTitle() {
        var layouts = store.get().layouts;
        if (preview >= layouts.size()) preview = -1;
        if(preview<0&&!layouts.isEmpty())preview=0;
        return preview == -1 ? "" : layouts.get(preview).name();
    }

    @Override
    public void onInitializeClient() {
        store.load();
        SortNowKey.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (store.updateContext(client)) { preview=-1; PreviewMode.set(this,false); sorter.reset(); }
            sorter.tick(client);
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen) || client.player == null) return;
            var geometry = (ContainerScreenAccessor) screen;
            int left = geometry.remembertoriesLeft();
            int top = geometry.remembertoriesTop();
            int right = left + geometry.remembertoriesWidth();
            int bottom=0;
            for(int i=0;i<InventoryPreferences.SLOT_COUNT;i++){
                var slot=InventoryView.slot(client.player,i);
                if(slot!=null)bottom=Math.max(bottom,slot.y+16);
            }
            int buttonY=Math.clamp(top+bottom+5,0,Math.max(0,height-20));
            int menuX = Math.clamp(left, 0, Math.max(0, width - 176));
            var widgets = Screens.getWidgets(screen);
            int firstIndex=widgets.size();
            widgets.add(Button.builder(Component.literal("Save inventory"), b ->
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
            ScreenEvents.afterBackground(screen).register((current, graphics, mouseX, mouseY, delta) -> {
                if (client.player == null) { PreviewOverlay.clear(current); EmptySlotGhosts.clear(current); return; }
                String title = previewTitle();
                if ((!store.get().ghosts && !PreviewMode.active(this)) || preview<0) { PreviewOverlay.clear(current); EmptySlotGhosts.clear(current); return; }
                Map<Integer,ItemSpec> layout;
                if (preview < 0) {
                    layout = Map.of();
                } else {
                    layout = new LinkedHashMap<>();
                    var remembered = store.get().layouts.get(preview);
                    for (int i = 0; i < remembered.slots().size(); i++)
                        if (!remembered.slots().get(i).empty()) layout.put(i, remembered.slots().get(i));
                }
                int actualLeft = geometry.remembertoriesLeft(), actualTop = geometry.remembertoriesTop();
                if(PreviewMode.active(this)) PreviewOverlay.update(current,actualLeft,actualTop,geometry.remembertoriesWidth(),title,layout,client.player);
                else PreviewOverlay.clear(current);
                EmptySlotGhosts.update(current,layout,PreviewMode.active(this));
                if(PreviewMode.active(this))return;
                for (var entry : layout.entrySet()) {
                    var slot = InventoryView.slot(client.player, entry.getKey());
                    if (slot == null || (slot.getItem().isEmpty()&&slot.getNoItemIcon()!=null)) continue;
                    PreviewPulse.draw(graphics, entry.getValue(), actualLeft + slot.x, actualTop + slot.y,PreviewMode.active(this));
                }
                graphics.nextStratum();
            });
        });
    }
}
