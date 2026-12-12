package mekanism.common.item;

import mekanism.port.neo.common.ItemHooks;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemRefinedGlowstoneIngot extends Item implements ItemHooks.Barter {

    public ItemRefinedGlowstoneIngot(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isPiglinCurrency(ItemStack stack) {
        return true;
    }
}
