package com.proxsyi.remembertories;

import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.InventoryView;
import com.proxsyi.remembertories.ui.*;
import com.terraformersmc.modmenu.gui.ModsScreen;
import com.terraformersmc.modmenu.gui.widget.ModListWidget;
import com.terraformersmc.modmenu.config.ModMenuConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.Items;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class PresentationCheck implements FabricClientGameTest {
    private static void check(boolean condition,String title){if(!condition)throw new AssertionError(title);System.out.println("PRESENTATION CHECK "+title);}
    private static boolean row(ModsScreen screen){
        return screen.children().stream().filter(w->w instanceof ModListWidget).map(w->(ModListWidget)w).flatMap(w->w.children().stream()).anyMatch(e->e.getMod().getId().equals("remembertories"));
    }
    private static Set<String> registry(){var ids=new HashSet<String>();FabricLoader.getInstance().getAllMods().forEach(m->ids.add(m.getMetadata().getId()));return ids;}
    private static boolean profileButton(net.minecraft.client.gui.screens.Screen s){
        return s.children().stream().anyMatch(w->w instanceof Button b&&b.visible&&b.getMessage().getString().equals("Save Profile"));
    }
    public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().create()){
            var server=world.getServer();world.getConnection().waitForChunksRender();
            server.runCommand("gamemode survival @p");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:iron_sword");
            world.getConnection().waitForClientboundPackets();c.waitTicks(3);
            c.runOnClient(mc->{var store=ModMenuAccess.store();store.setScope(false);var p=store.get();p.enabled=false;p.mode=InventoryPreferences.Mode.INSTANT;while(p.visibleSort)VisibleModeSettings.cycle(p);p.layouts.clear();p.rules.clear();p.lockedSlots.clear();p.layouts.add(new InventoryPreferences.Layout("Fixture",InventoryView.remember(mc.player),true));KitSelection.select("Fixture");DropPreferences.setGlobal(false);store.save();ModMenuAccess.sorter().reset();});
            var before=registry();
            var filter=c.computeOnClient(mc->Set.copyOf(ModMenuConfig.HIDDEN_MODS.getValue()));
            var sent=new AtomicInteger();ClientSendMessageEvents.COMMAND.register(command->{if(command.equals("rhu"))sent.incrementAndGet();});
            c.setScreen(()->new ModsScreen(null));c.waitTicks(3);
            check(c.computeOnClient(mc->row((ModsScreen)mc.gui.screen())),"ordinary row visible before toggle");
            c.setScreen(()->null);c.waitTick();
            c.runOnClient(mc->mc.getConnection().sendCommand("rhu"));c.waitTicks(2);
            check(PresentationMode.active()&&sent.get()==0,"local command handled without outbound command");
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(3);
            check(c.computeOnClient(mc->!profileButton(mc.gui.screen())),"inventory controls omitted");
            server.runCommand("item replace entity @p hotbar.0 with minecraft:air");
            server.runCommand("item replace entity @p hotbar.1 with minecraft:iron_sword");
            world.getConnection().waitForClientboundPackets();c.waitTicks(3);
            var key=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
            c.getInput().pressKey(key);
            c.waitFor(mc->InventoryView.stack(mc.player,0).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,1).isEmpty(),100);
            check(c.computeOnClient(mc->mc.gui.screen() instanceof InventoryScreen),"sorting still works through keybind");
            c.setScreen(()->new ModsScreen(null));c.waitTicks(3);
            check(c.computeOnClient(mc->!row((ModsScreen)mc.gui.screen())&&mc.gui.screen().children().stream().filter(w->w instanceof ModListWidget).map(w->(ModListWidget)w).anyMatch(w->!w.children().isEmpty())),"local presentation row filtered, other rows intact");
            check(before.equals(registry())&&filter.equals(c.computeOnClient(mc->Set.copyOf(ModMenuConfig.HIDDEN_MODS.getValue()))),"registry and Mod Menu filter preferences unchanged");
            c.setScreen(()->null);c.waitTick();
            c.runOnClient(mc->mc.getConnection().sendCommand("rhu"));c.waitTicks(2);
            check(!PresentationMode.active()&&sent.get()==0,"second toggle restored normal presentation locally");
            c.setScreen(()->new ModsScreen(null));c.waitTicks(3);
            check(c.computeOnClient(mc->row((ModsScreen)mc.gui.screen())),"normal row restored");
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(3);
            check(c.computeOnClient(mc->profileButton(mc.gui.screen())),"inventory controls restored");
            c.setScreen(()->null);
            System.out.println("PRESENTATION CHECK VERIFIED");
        }
    }
}
