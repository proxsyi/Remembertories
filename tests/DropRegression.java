package com.proxsyi.remembertories;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.InventoryView;
import com.proxsyi.remembertories.ui.ModMenuAccess;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.Items;
import java.util.Arrays;
public final class DropRegression implements FabricClientGameTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);System.out.println("DROP REGRESSION "+msg);}
 public void runTest(ClientGameTestContext c){
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 server.runCommand("gamemode survival @p");
 server.runCommand("item replace entity @p hotbar.0 with minecraft:golden_apple 64");
 server.runCommand("item replace entity @p hotbar.1 with minecraft:golden_apple 64");
 server.runCommand("item replace entity @p hotbar.2 with minecraft:iron_sword");
 server.runCommand("item replace entity @p hotbar.3 with minecraft:diamond_pickaxe");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 c.runOnClient(mc->{var store=ModMenuAccess.store();store.setScope(false);var p=store.get();p.enabled=false;p.mode=InventoryPreferences.Mode.DELAYED;p.setDelayRange(200,200);p.layouts.clear();p.rules.clear();p.lockedSlots.clear();p.layouts.add(new InventoryPreferences.Layout("DropQA",InventoryView.remember(mc.player),true));DropPreferences.setGlobal(false);DropPreferences.setLayout(mc,store,"DropQA",true);KitSelection.select("DropQA");StackQuantitySettings.setExact(false);StackCombineSettings.setEnabled(true);while(!p.visibleSort||VisibleModeSettings.interruptible())VisibleModeSettings.cycle(p);store.save();ModMenuAccess.sorter().reset();});
 // Two occupied assigned slots must be cleared by THROW, never picked up or staged.
 server.runCommand("item replace entity @p hotbar.0 with minecraft:dirt 32");
 server.runCommand("item replace entity @p hotbar.2 with minecraft:cobblestone 32");
 server.runCommand("item replace entity @p hotbar.3 with minecraft:air");
 server.runCommand("item replace entity @p hotbar.4 with minecraft:iron_sword");
 server.runCommand("item replace entity @p hotbar.5 with minecraft:diamond_pickaxe");
 server.runCommand("item replace entity @p hotbar.6 with minecraft:golden_apple 64");
 server.runCommand("item replace entity @p hotbar.7 with minecraft:golden_apple 64");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 var key=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
 c.getInput().pressKey(key);c.waitForScreen(InventoryScreen.class);
 c.waitFor(mc->InventoryView.stack(mc.player,0).isEmpty(),100);
 check(c.computeOnClient(mc->InventoryView.stack(mc.player,2).is(Items.COBBLESTONE)&&mc.player.inventoryMenu.getCarried().isEmpty()),"first drop removes directly from assigned slot");
 boolean observedSort=false,observedSecondDrop=false;
 for(int tick=0;tick<150;tick++){
   c.waitTick();
   var state=c.computeOnClient(mc->new boolean[]{
      mc.player.inventoryMenu.getCarried().is(Items.DIRT)||mc.player.inventoryMenu.getCarried().is(Items.COBBLESTONE),
      InventoryView.stack(mc.player,0).is(Items.GOLDEN_APPLE)||InventoryView.stack(mc.player,3).is(Items.DIAMOND_PICKAXE),
      InventoryView.stack(mc.player,2).isEmpty(),
      mc.gui.screen()==null});
   if(state[0])throw new AssertionError("surplus ever placed on cursor");
   if(state[1])observedSort=true;
   if(state[2]){if(!observedSort)throw new AssertionError("second drop before eligible sort");observedSecondDrop=true;}
   if(state[3])break;
 }
 check(observedSort&&observedSecondDrop,"completed a sort between two drops; unwanted items never touched cursor");
 check(c.computeOnClient(mc->mc.gui.screen()==null&&InventoryView.stack(mc.player,0).getCount()==64&&InventoryView.stack(mc.player,1).getCount()==64&&InventoryView.stack(mc.player,2).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,3).is(Items.DIAMOND_PICKAXE)&&InventoryView.stack(mc.player,6).isEmpty()&&InventoryView.stack(mc.player,7).isEmpty()),"keeps exactly two full stacks, sword and pickaxe");
 server.runCommand("kill @e[type=minecraft:item]");
 // Full stack mode consolidates a loose stack into its intended destination.
 c.runOnClient(mc->{var store=ModMenuAccess.store();var p=store.get();p.mode=InventoryPreferences.Mode.INSTANT;while(p.visibleSort)VisibleModeSettings.cycle(p);store.save();ModMenuAccess.sorter().reset();});
 server.runCommand("item replace entity @p hotbar.0 with minecraft:golden_apple 40");
 server.runCommand("item replace entity @p hotbar.6 with minecraft:golden_apple 24");
 server.runCommand("item replace entity @p hotbar.7 with minecraft:dirt 1");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 c.getInput().pressKey(key);
 c.waitFor(mc->InventoryView.stack(mc.player,0).getCount()==64&&InventoryView.stack(mc.player,6).isEmpty()&&InventoryView.stack(mc.player,7).isEmpty(),100);
 check(c.computeOnClient(mc->mc.gui.screen()==null&&InventoryView.stack(mc.player,1).getCount()==64),"instant background merges compatible stack and drops only surplus");
 }
 // Use a fresh world for exact-count assertions; no outstanding clicks from the prior case.
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 server.runCommand("gamemode survival @p");
 server.runCommand("item replace entity @p hotbar.0 with minecraft:golden_apple 24");
 server.runCommand("item replace entity @p hotbar.1 with minecraft:golden_apple 24");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 c.waitFor(mc->InventoryView.stack(mc.player,0).getCount()==24&&InventoryView.stack(mc.player,1).getCount()==24,100);
 c.runOnClient(mc->{var store=ModMenuAccess.store();store.setScope(false);var p=store.get();p.enabled=false;p.mode=InventoryPreferences.Mode.INSTANT;while(p.visibleSort)VisibleModeSettings.cycle(p);p.layouts.clear();p.rules.clear();p.lockedSlots.clear();p.layouts.add(new InventoryPreferences.Layout("DropQA",InventoryView.remember(mc.player),true));DropPreferences.setLayout(mc,store,"DropQA",true);KitSelection.select("DropQA");StackQuantitySettings.setExact(true);StackCombineSettings.setEnabled(true);if(QuantityDropPolicy.quantity(p.layouts.getFirst().slots().get(0))!=24||QuantityDropPolicy.quantity(p.layouts.getFirst().slots().get(1))!=24)throw new AssertionError("fixture did not save 24+24");store.save();ModMenuAccess.sorter().reset();});
 server.runCommand("item replace entity @p hotbar.0 with minecraft:golden_apple 50");
 server.runCommand("item replace entity @p hotbar.1 with minecraft:air");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 var key=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
 c.getInput().pressKey(key);
 c.waitFor(mc->InventoryView.stack(mc.player,0).getCount()==24&&InventoryView.stack(mc.player,1).getCount()==24,120);
 check(c.computeOnClient(mc->mc.player.inventoryMenu.getCarried().isEmpty()&&mc.gui.screen()==null),"exact-count mode drops only 2 and restores both 24-item stacks");
 System.out.println("DROP REGRESSION VERIFIED");
 }
 }
}
