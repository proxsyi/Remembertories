package com.proxsyi.remembertories.sort;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
final class WeaponClassification {
    static boolean weapon(ItemStack stack){
        return !stack.isEmpty()&&(stack.has(DataComponents.WEAPON)||stack.has(DataComponents.PIERCING_WEAPON)||stack.has(DataComponents.KINETIC_WEAPON)||stack.typeHolder().is(ItemTags.WEAPON_ENCHANTABLE)||stack.typeHolder().is(ItemTags.BOW_ENCHANTABLE)||stack.typeHolder().is(ItemTags.CROSSBOW_ENCHANTABLE)||stack.typeHolder().is(ItemTags.TRIDENT_ENCHANTABLE));
    }
 }
