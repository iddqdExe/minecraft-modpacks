package rearth.oritech.port.neo.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Фабрика меню, которая читает данные открытия из буфера, как IContainerFactory NeoForge. */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
    T create(int windowId, Inventory inventory, RegistryFriendlyByteBuf data);
}
