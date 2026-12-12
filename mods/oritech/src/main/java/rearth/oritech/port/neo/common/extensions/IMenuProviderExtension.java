package rearth.oritech.port.neo.common.extensions;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Доп. данные меню, как IMenuProviderExtension NeoForge: {@link #writeClientSideData} пишет в буфер открытия
 * раньше данных из openMenu(…). Вызывает {@link IPlayerExtension#openMenu}.
 */
public interface IMenuProviderExtension {
    default void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
    }
}
