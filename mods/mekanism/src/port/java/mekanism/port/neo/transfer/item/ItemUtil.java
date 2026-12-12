package mekanism.port.neo.transfer.item;

import mekanism.port.neo.transfer.ResourceHandler;
import net.minecraft.world.item.ItemStack;

public final class ItemUtil {
    private ItemUtil() {}

    public static ItemStack getStack(ResourceHandler<ItemResource> handler, int slot) {
        return handler.getResource(slot).toStack(handler.getAmountAsInt(slot));
    }
}
