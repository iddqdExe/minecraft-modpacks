package rearth.oritech.port.neo.common.extensions;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import rearth.oritech.port.neo.network.IContainerFactory;

/** Тип меню с данными открытия, как IMenuTypeExtension.create NeoForge. */
public final class IMenuTypeExtension {
    private IMenuTypeExtension() {
    }

    public static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
        return new ExtendedMenuType<>((id, inventory, data) -> factory.create(id, inventory, data.reader(inventory.player.registryAccess())), MenuOpenData.STREAM_CODEC);
    }
}
