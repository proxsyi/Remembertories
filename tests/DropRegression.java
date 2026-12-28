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
 private static void clickSlot(ClientGameTestContext c,int slot){
 var point=c.computeOnClient(mc->{var screen=mc.gui.screen();var geo=(com.proxsyi.remembertories.mixin.ContainerScreenAccessor)screen;var target=InventoryView.slot(mc.player,slot);var w=mc.getWindow();return new double[]{(geo.remembertoriesLeft()+target.x+8.0)*w.getScreenWidth()/screen.width,(geo.remembertoriesTop()+target.y+8.0)*w.getScreenHeight()/screen.height};});
 c.getInput().setCursorPos(point[0],point[1]);c.waitTick();
 c.runOnClient(mc->{var mouse=(com.proxsyi.remembertories.mixin.MousePositionAccessor)mc.mouseHandler;mouse.remembertoriesX(point[0]);mouse.remembertoriesY(point[1]);});
 c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTicks(2);
 }
 public void runTest(ClientGameTestContext c){
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 check(c.computeOnClient(mc->{var store=ModMenuAccess.store();return !store.usingScope()&&store.get().layouts.isEmpty()&&store.setScope(true)&&store.get().layouts.isEmpty()&&store.setScope(false)&&store.get().layouts.isEmpty();}),"fresh global and local saves start with zero profiles");
 server.runCommand("gamemode survival @p");
 server.runCommand("item replace entity @p hotbar.0 with minecraft:golden_apple 64");
 server.runCommand("item replace entity @p hotbar.1 with minecraft:golden_apple 64");
 server.runCommand("item replace entity @p hotbar.2 with minecraft:iron_sword");
 server.runCommand("item replace entity @p hotbar.3 with minecraft:diamond_pickaxe");
 server.runCommand("item replace entity @p hotbar.8 with minecraft:bow");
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
 server.runCommand("item replace entity @p hotbar.8 with minecraft:wooden_sword");
 server.runCommand("item replace entity @p inventory.1 with minecraft:bow");
 server.runCommand("item replace entity @p inventory.2 with minecraft:crossbow");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 var key=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
 c.getInput().pressKey(key);c.waitForScreen(InventoryScreen.class);
 c.waitFor(mc->InventoryView.stack(mc.player,0).isEmpty(),100);
 check(c.computeOnClient(mc->InventoryView.stack(mc.player,2).is(Items.COBBLESTONE)&&mc.player.inventoryMenu.getCarried().isEmpty()),"first drop removes directly from assigned slot");
 boolean observedSort=false,observedSecondDrop=false;
 for(int tick=0;tick<300;tick++){
   c.waitTick();
   var state=c.computeOnClient(mc->new boolean[]{
      mc.player.inventoryMenu.getCarried().is(Items.DIRT)||mc.player.inventoryMenu.getCarried().is(Items.COBBLESTONE)||mc.player.inventoryMenu.getCarried().is(Items.WOODEN_SWORD)||mc.player.inventoryMenu.getCarried().is(Items.CROSSBOW),
      InventoryView.stack(mc.player,0).is(Items.GOLDEN_APPLE)||InventoryView.stack(mc.player,3).is(Items.DIAMOND_PICKAXE),
      InventoryView.stack(mc.player,2).isEmpty(),
      mc.gui.screen()==null});
   if(state[0])throw new AssertionError("surplus ever placed on cursor");
   if(state[1])observedSort=true;
   if(state[2]){if(!observedSort)throw new AssertionError("second drop before eligible sort");observedSecondDrop=true;}
   if(state[3])break;
 }
 check(observedSort&&observedSecondDrop,"completed a sort between two drops; unwanted items never touched cursor");
 check(c.computeOnClient(mc->mc.gui.screen()==null&&InventoryView.stack(mc.player,0).getCount()==64&&InventoryView.stack(mc.player,1).getCount()==64&&InventoryView.stack(mc.player,2).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,3).is(Items.DIAMOND_PICKAXE)&&InventoryView.stack(mc.player,6).isEmpty()&&InventoryView.stack(mc.player,7).isEmpty()&&InventoryView.stack(mc.player,8).is(Items.BOW)&&InventoryView.stack(mc.player,10).isEmpty()&&InventoryView.stack(mc.player,11).isEmpty()),"keeps two full stacks, sword, pickaxe and exact original bow; drops surplus sword and ranged alternative");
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
 }
 // Regression from a real player report: several partial stacks, older saved
 // profile, auto-drop enabled, and explicit B after ordinary player clicks.
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 server.runCommand("gamemode survival @p");
 server.runCommand("item replace entity @p hotbar.0 with minecraft:bread 10");
 server.runCommand("item replace entity @p hotbar.1 with minecraft:bread 10");
 server.runCommand("item replace entity @p hotbar.4 with minecraft:oak_planks 32");
 server.runCommand("item replace entity @p hotbar.7 with minecraft:torch 24");
 server.runCommand("item replace entity @p inventory.22 with minecraft:stone 48");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 c.runOnClient(mc->{var store=ModMenuAccess.store();store.setScope(false);var p=store.get();p.enabled=false;p.mode=InventoryPreferences.Mode.INSTANT;while(p.visibleSort)VisibleModeSettings.cycle(p);p.layouts.clear();p.rules.clear();p.lockedSlots.clear();var old=InventoryView.remember(mc.player).stream().map(i->new ItemSpec(i.id(),i.encoded(),i.components(),i.tags().stream().filter(t->!t.startsWith("remembertories:count/")&&!t.startsWith("remembertories:capacity/")).toList())).toList();p.layouts.add(new InventoryPreferences.Layout("LegacyMerge",old,true));DropPreferences.setGlobal(false);DropPreferences.setLayout(mc,store,"LegacyMerge",true);KitSelection.select("LegacyMerge");StackQuantitySettings.setExact(false);StackCombineSettings.setEnabled(true);store.save();ModMenuAccess.sorter().reset();});
 server.runCommand("item replace entity @p inventory.13 with minecraft:oak_planks 16");
 server.runCommand("item replace entity @p inventory.21 with minecraft:oak_planks 16");
 server.runCommand("item replace entity @p inventory.15 with minecraft:stone 32");
 server.runCommand("item replace entity @p inventory.23 with minecraft:stone 16");
 server.runCommand("item replace entity @p inventory.24 with minecraft:torch 24");
 world.getConnection().waitForClientboundPackets();c.waitTicks(3);
 c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(3);
 clickSlot(c,22);clickSlot(c,21);
 clickSlot(c,33);clickSlot(c,34);
 check(c.computeOnClient(mc->InventoryView.stack(mc.player,21).getCount()==16&&InventoryView.stack(mc.player,34).getCount()==24&&mc.player.inventoryMenu.getCarried().isEmpty()),"fixture manually relocated partial stacks "+c.computeOnClient(mc->"21="+InventoryView.stack(mc.player,21).getCount()+" 34="+InventoryView.stack(mc.player,34).getCount()+" cursor="+mc.player.inventoryMenu.getCarried().getCount()));
 var key=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
 c.getInput().pressKey(key);
 c.waitFor(mc->InventoryView.stack(mc.player,4).getCount()==64&&InventoryView.stack(mc.player,31).getCount()==64&&InventoryView.stack(mc.player,7).getCount()==48&&InventoryView.stack(mc.player,0).getCount()==20&&InventoryView.stack(mc.player,1).isEmpty()&&InventoryView.stack(mc.player,21).isEmpty()&&InventoryView.stack(mc.player,30).isEmpty()&&InventoryView.stack(mc.player,24).isEmpty()&&InventoryView.stack(mc.player,32).isEmpty()&&InventoryView.stack(mc.player,34).isEmpty()&&mc.player.inventoryMenu.getCarried().isEmpty(),120);
 check(c.computeOnClient(mc->mc.gui.screen() instanceof InventoryScreen&&mc.player.inventoryMenu.getCarried().isEmpty()&&InventoryView.stack(mc.player,21).isEmpty()&&InventoryView.stack(mc.player,30).isEmpty()&&InventoryView.stack(mc.player,24).isEmpty()&&InventoryView.stack(mc.player,32).isEmpty()&&InventoryView.stack(mc.player,34).isEmpty()),"legacy mixed stacks consolidate into saved slots after explicit B; only true excess dropped");
 }
 // Real death, native death packet, respawn and ground loot pickup. No saved
 // profile may be added; global drop is enabled to prove recovery never throws.
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 server.runCommand("gamemode survival @p");
 c.runOnClient(mc->{var store=ModMenuAccess.store();store.setScope(false);var p=store.get();p.enabled=false;p.mode=InventoryPreferences.Mode.INSTANT;p.saveOnDeath=true;while(p.visibleSort)VisibleModeSettings.cycle(p);p.layouts.clear();p.rules.clear();p.lockedSlots.clear();KitSelection.selectAuto();DropPreferences.setGlobal(false);store.save();ModMenuAccess.sorter().reset();});
 server.runCommand("item replace entity @p hotbar.5 with minecraft:iron_sword");
 server.runCommand("item replace entity @p hotbar.8 with minecraft:bow");
 server.runCommand("item replace entity @p inventory.12 with minecraft:bread 13");
 world.getConnection().waitForClientboundPackets();c.waitTicks(4);
 // Kill immediately after acquisition, before the scheduled checkpoint.
 var point=c.computeOnClient(mc->mc.player.blockPosition());
 server.runCommand("kill @p");
 c.waitFor(mc->mc.player!=null&&!mc.player.isAlive(),100);
 check(c.computeOnClient(mc->com.proxsyi.remembertories.sort.DeathRecovery.pending(mc,ModMenuAccess.store())&&com.proxsyi.remembertories.sort.DeathRecovery.coordinates().contains(point.getX()+", "+point.getY()+", "+point.getZ())), "native death captured living inventory and exact coordinates");
 c.runOnClient(mc->mc.player.respawn());
 c.waitFor(mc->mc.player!=null&&mc.player.isAlive()&&mc.gui.screen()==null,150);
 world.getConnection().waitForClientboundPackets();
 server.runCommand("tp @p "+(point.getX()+0.5)+" "+point.getY()+" "+(point.getZ()+0.5));
 server.runCommand("give @p minecraft:dirt 1");
 world.getConnection().waitForClientboundPackets();c.waitTicks(4);
 c.runOnClient(mc->{var store=ModMenuAccess.store();store.get().enabled=true;DropPreferences.setGlobal(true);store.save();ModMenuAccess.sorter().reset();});
 server.runCommand("tp @e[type=minecraft:item] @p");
 c.waitFor(mc->InventoryView.stack(mc.player,5).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,8).is(Items.BOW)&&InventoryView.stack(mc.player,21).is(Items.BREAD),250);
 check(c.computeOnClient(mc->{var p=ModMenuAccess.store().get();return p.layouts.isEmpty()&&InventoryView.stack(mc.player,21).getCount()==13&&InventoryView.remember(mc.player).stream().anyMatch(i->i.id().equals("minecraft:dirt"))&&mc.player.inventoryMenu.getCarried().isEmpty();}),"real ground loot restored its original slots and quantities without dropping extra items or adding a saved profile");

 // Selected Inventory priority must use the normal profile when B is pressed;
 // the actual Sort Death inventory button is an independent recovery request.
 c.waitTicks(3);
 c.runOnClient(mc->{var store=ModMenuAccess.store();var p=store.get();p.enabled=false;p.deathSortPriority=false;var slots=new java.util.ArrayList<>(InventoryView.remember(mc.player));slots.set(1,slots.get(5));slots.set(5,ItemSpec.EMPTY);slots.set(2,slots.get(8));slots.set(8,ItemSpec.EMPTY);p.layouts.add(new InventoryPreferences.Layout("Regular",slots,true));KitSelection.select("Regular");store.save();ModMenuAccess.sorter().reset();});
 long secondDeadline=System.nanoTime()+11_000_000_000L;c.waitFor(mc->System.nanoTime()>=secondDeadline,500);
 var secondPoint=c.computeOnClient(mc->mc.player.blockPosition());
 server.runCommand("kill @p");c.waitFor(mc->mc.player!=null&&!mc.player.isAlive(),100);c.runOnClient(mc->mc.player.respawn());
 c.waitFor(mc->mc.player!=null&&mc.player.isAlive()&&mc.gui.screen()==null,150);
 world.getConnection().waitForClientboundPackets();
 server.runCommand("tp @p "+(secondPoint.getX()+0.5)+" "+secondPoint.getY()+" "+(secondPoint.getZ()+0.5));
 server.runCommand("tp @e[type=minecraft:item] @p");
 c.waitFor(mc->{var items=InventoryView.remember(mc.player);return items.stream().anyMatch(i->i.id().equals("minecraft:iron_sword"))&&items.stream().anyMatch(i->i.id().equals("minecraft:bow"))&&items.stream().anyMatch(i->i.id().equals("minecraft:bread"));},250);
 c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(3);
 var sortKey=c.computeOnClient(mc->Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.remembertories.sort_now")).findFirst().orElseThrow());
 c.getInput().pressKey(sortKey);
 c.waitFor(mc->InventoryView.stack(mc.player,1).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,2).is(Items.BOW)&&mc.player.inventoryMenu.getCarried().isEmpty(),150);
 check(c.computeOnClient(mc->com.proxsyi.remembertories.sort.DeathRecovery.pending(mc,ModMenuAccess.store())&&KitSelection.selectedName().equals("Regular")&&mc.gui.screen() instanceof InventoryScreen),"B honors Selected Inventory priority and keeps death recovery available");
 c.waitTicks(3);
 var buttonPoint=c.computeOnClient(mc->{var screen=mc.gui.screen();var b=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button x&&x.visible&&x.active&&x.getMessage().getString().equals("Sort Death")).map(w->(net.minecraft.client.gui.components.Button)w).findFirst().orElseThrow();var win=mc.getWindow();return new double[]{(b.getX()+b.getWidth()/2.0)*win.getScreenWidth()/screen.width,(b.getY()+b.getHeight()/2.0)*win.getScreenHeight()/screen.height};});
 c.getInput().setCursorPos(buttonPoint[0],buttonPoint[1]);c.waitTick();
 c.runOnClient(mc->{var mouse=(com.proxsyi.remembertories.mixin.MousePositionAccessor)mc.mouseHandler;mouse.remembertoriesX(buttonPoint[0]);mouse.remembertoriesY(buttonPoint[1]);});
 c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
 c.waitFor(mc->InventoryView.stack(mc.player,5).is(Items.IRON_SWORD)&&InventoryView.stack(mc.player,8).is(Items.BOW)&&InventoryView.stack(mc.player,21).is(Items.BREAD)&&mc.player.inventoryMenu.getCarried().isEmpty(),150);
 check(c.computeOnClient(mc->KitSelection.selectedName().equals("Regular")&&ModMenuAccess.store().get().layouts.size()==1&&mc.gui.screen() instanceof InventoryScreen),"Sort Death button restores death layout without changing selected profile");
 }
 // Empty-inventory /kill still records the location without enabling a phantom recovery sort.
 try(var world=c.worldBuilder().create()){
 var server=world.getServer();world.getConnection().waitForChunksRender();
 c.runOnClient(mc->{var prefs=ModMenuAccess.store().get();prefs.enabled=false;prefs.saveOnDeath=true;});
 c.waitTicks(4);
 var point=c.computeOnClient(mc->mc.player.blockPosition());
 server.runCommand("kill @p");c.waitFor(mc->mc.player!=null&&!mc.player.isAlive(),100);
 check(c.computeOnClient(mc->com.proxsyi.remembertories.sort.DeathRecovery.pending(mc,ModMenuAccess.store())&&!com.proxsyi.remembertories.sort.DeathRecovery.hasItems(mc,ModMenuAccess.store())&&com.proxsyi.remembertories.sort.DeathRecovery.coordinates().contains(point.getX()+", "+point.getY()+", "+point.getZ())), "empty inventory /kill records death coordinates without creating inventory targets");
 c.runOnClient(mc->mc.player.respawn());c.waitFor(mc->mc.player!=null&&mc.player.isAlive(),150);
 }
 check(c.computeOnClient(mc->{var text=com.proxsyi.remembertories.ui.TooltipBullets.format("ON: Enable it.\nOFF: Disable it.\n? Helpful note.",com.proxsyi.remembertories.ui.TooltipBullets.Tag.CHEAT_WARNING);var bold=text.getSiblings().stream().filter(x->x.getStyle().isBold()).map(x->x.getString()).toList();return bold.equals(java.util.List.of("ON:","OFF:"));}),"only tooltip option names are bold");
 System.out.println("DROP REGRESSION VERIFIED");
 }
}
