package mekanism.common.item.gear;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public abstract class ItemSpecialArmor extends Item {

    protected ItemSpecialArmor(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, net.fabricmc.fabric.api.item.v1.EnchantingContext context) {
        return stack.has(DataComponents.ENCHANTABLE) && super.canBeEnchantedWith(stack, enchantment, context);
    }
}
