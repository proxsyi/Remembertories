package com.proxsyi.remembertories.sort;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import com.proxsyi.remembertories.model.TypeSort;
import com.proxsyi.remembertories.model.EquipmentQuality;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.ItemEnchantments;
final class ItemCategories {
    static List<String> tags(ItemStack stack){
        var tags=new TreeSet<String>();
        stack.typeHolder().tags().forEach(t->tags.add(t.location().toString()));
        tags.add("remembertories:classified");
        var eq=stack.get(DataComponents.EQUIPPABLE);
        if(eq!=null&&eq.slot().isArmor()&&(eq.damageOnHurt()||stack.typeHolder().is(ItemTags.ARMOR_ENCHANTABLE))){
            String slot=switch(eq.slot()){case FEET->"feet";case LEGS->"legs";case CHEST->"chest";case HEAD->"head";default->"";};
            if(!slot.isEmpty())tags.add(TypeSort.PREFIX+"armor/"+slot);
        }
        if(stack.has(DataComponents.FOOD))tags.add(TypeSort.PREFIX+"food");
        if(stack.has(DataComponents.WEAPON)||stack.has(DataComponents.PIERCING_WEAPON)||stack.has(DataComponents.KINETIC_WEAPON)||stack.typeHolder().is(ItemTags.WEAPON_ENCHANTABLE)||stack.typeHolder().is(ItemTags.BOW_ENCHANTABLE)||stack.typeHolder().is(ItemTags.CROSSBOW_ENCHANTABLE)||stack.typeHolder().is(ItemTags.TRIDENT_ENCHANTABLE))tags.add(TypeSort.PREFIX+"weapons");
        if(stack.has(DataComponents.TOOL)&&!tags.contains(TypeSort.PREFIX+"weapons"))tags.add(TypeSort.PREFIX+"tools");
        int material=EquipmentQuality.material(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),List.copyOf(tags));
        if(material>=0)tags.add(EquipmentQuality.PREFIX+"tier/"+material);
        var ench=stack.get(DataComponents.ENCHANTMENTS);
        int levels=0;
        if(ench!=null)for(var entry:ench.entrySet())levels+=Math.max(0,entry.getIntValue());
        tags.add(EquipmentQuality.PREFIX+"enchant/"+Math.min(59,levels));
        var modifiers=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        double stats=0;
        if(modifiers!=null)for(var entry:modifiers.modifiers()){
            var attr=entry.attribute();
            var amount=entry.modifier().amount();
            if(attr.equals(Attributes.ATTACK_DAMAGE))stats+=Math.max(0,amount)*8;
            else if(attr.equals(Attributes.ARMOR))stats+=Math.max(0,amount)*9;
            else if(attr.equals(Attributes.ARMOR_TOUGHNESS))stats+=Math.max(0,amount)*5;
        }
        tags.add(EquipmentQuality.PREFIX+"stats/"+Math.clamp((int)stats,0,100));
        tags.add("remembertories:ranked");
        return List.copyOf(tags);
    }
}
