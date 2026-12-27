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
        int count = store.get().layouts.size() + 1;
        preview = Math.floorMod(preview + 1 + delta, count) - 1;
    }

    public void preview(int index){ preview=index; }

    public String previewTitle() {
        var layouts = store.get().layouts;
        if (preview >= layouts.size()) preview = -1;
        return preview == -1 ? "Combined layout" : layouts.get(preview).name();
    }

    @Override
    public void onInitializeClient() {
        store.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (store.updateContext(client)) { preview=-1; sorter.reset(); }
            sorter.tick(client);
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen) || client.player == null) return;
            var geometry = (ContainerScreenAccessor) screen;
            int left = geometry.remembertoriesLeft();
            int top = geometry.remembertoriesTop();
            int right = left + geometry.remembertoriesWidth();
            int buttonY = Math.max(2, top - 24);
            int menuX = Math.clamp(left, 0, Math.max(0, width - 176));
            var widgets = Screens.getWidgets(screen);
            widgets.add(Button.builder(Component.literal("Save inventory"), b ->
                client.gui.setScreen(new LayoutScreen(screen, this, store, sorter, true)))
                .bounds(menuX, buttonY, 84, 20).build());
            widgets.add(Button.builder(Component.literal("Saved inventories"), b ->
                client.gui.setScreen(new LayoutScreen(screen, this, store, sorter, false)))
                .bounds(menuX + 86, buttonY, 90, 20).build());
            widgets.add(Button.builder(Component.literal("‹"), b -> cycle(-1))
                .bounds(Math.max(0, left - 22), top + 34, 20, 20).build());
            widgets.add(Button.builder(Component.literal("›"), b -> cycle(1))
                .bounds(Math.min(Math.max(0,width - 20), right + 2), top + 34, 20, 20).build());

            ScreenEvents.afterExtract(screen).register((current, graphics, mouseX, mouseY, delta) -> {
                if (!store.get().ghosts || client.player == null) return;
                String title = previewTitle();
                Map<Integer,ItemSpec> layout;
                if (preview < 0) {
                    layout = SlotPlanner.targets(store.get(), InventoryView.ids(client.player));
                } else {
                    layout = new LinkedHashMap<>();
                    var remembered = store.get().layouts.get(preview);
                    for (int i = 0; i < remembered.slots().size(); i++)
                        if (!remembered.slots().get(i).empty()) layout.put(i, remembered.slots().get(i));
                }
                int actualLeft = geometry.remembertoriesLeft(), actualTop = geometry.remembertoriesTop();
                graphics.centeredText(client.font, title, actualLeft + geometry.remembertoriesWidth()/2,
                        actualTop + 74, 0xFFFFFFFF);
                var ids = InventoryView.ids(client.player);
                for (var entry : layout.entrySet()) {
                    var slot = InventoryView.slot(client.player, entry.getKey());
                    if (slot == null || ids.get(entry.getKey()).equals(entry.getValue().id())) continue;
                    Ghosts.draw(graphics, entry.getValue(), actualLeft + slot.x, actualTop + slot.y,
                            !slot.getItem().isEmpty());
                }
            });
        });
    }
}
