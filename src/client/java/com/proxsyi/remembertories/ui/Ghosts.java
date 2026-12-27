package com.proxsyi.remembertories.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.proxsyi.remembertories.model.ItemSpec;
import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class Ghosts {
    private Ghosts() {}
    private static LocalPlayer owner;
    private static final Map<ItemSpec,ItemStack> CACHE=new LinkedHashMap<>(96,0.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<ItemSpec,ItemStack> e){return size()>256;}
    };
    public static ItemStack resolve(String itemId) {
        if (itemId == null || itemId.isBlank()) return ItemStack.EMPTY;
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(id).map(item -> item.getDefaultInstance()).orElse(ItemStack.EMPTY);
    }

    /** Resolve complete component data against the current client's live registry.
     * Minecraft supplies the baked models and textures, including accepted resource packs.
     */
    public static ItemStack stack(ItemSpec spec,LocalPlayer player) {
        if(spec.empty()||spec.incomplete())return ItemStack.EMPTY;
        if(owner!=player){owner=player;CACHE.clear();}
        ItemStack stack=CACHE.get(spec);
        if(stack!=null)return stack;
        stack=resolve(spec.id());
        if(!spec.encoded().isEmpty()&&player!=null){
            try {
                var ops=player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
                stack=ItemStack.CODEC.parse(ops,JsonParser.parseString(spec.encoded())).result().orElse(ItemStack.EMPTY);
            }catch(RuntimeException ignored){stack=ItemStack.EMPTY;}
        }
        CACHE.put(spec,stack);return stack;
    }

    public static void draw(GuiGraphicsExtractor graphics, ItemSpec spec, int x, int y, boolean occupied) {
        var stack=stack(spec,Minecraft.getInstance().player);
        if (stack.isEmpty()) return;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + (occupied ? 7 : 0), y + (occupied ? 7 : 0));
        if (occupied) graphics.pose().scale(0.56f, 0.56f);
        graphics.fakeItem(stack, 0, 0);
        // Match the familiar vanilla ghost-recipe look, rather than rendering a real stack.
        int mask=PreviewPulse.mask();
        if(mask!=0)graphics.fill(0, 0, 16, 16, mask);
        graphics.pose().popMatrix();
    }
}
