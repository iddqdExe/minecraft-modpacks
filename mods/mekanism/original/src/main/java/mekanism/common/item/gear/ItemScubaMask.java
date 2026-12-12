package mekanism.common.item.gear;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class ItemScubaMask extends ItemSpecialArmor {

    public ItemScubaMask(Item.Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE)
              //Same enchantment value as iron and turtle
              .enchantable(9)
              .equippable(EquipmentSlot.HEAD)
        );
    }

    @Override
    public boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, net.fabricmc.fabric.api.item.v1.EnchantingContext context) {
        return enchantment.is(Enchantments.AQUA_AFFINITY) || super.canBeEnchantedWith(stack, enchantment, context);
    }
}
