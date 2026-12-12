package mekanism.port.neo.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Фабрика меню, которая читает данные открытия из буфера, как IContainerFactory NeoForge. */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
    StreamCodec<ByteBuf, byte[]> OPENING_DATA = ByteBufCodecs.byteArray(1 << 20);

    T create(int windowId, Inventory inventory, RegistryFriendlyByteBuf data);

    default T createWithData(int windowId, Inventory inventory, byte[] rawData) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(rawData), inventory.player.registryAccess());
        try {
            T menu = create(windowId, inventory, buffer);
            if (buffer.isReadable()) {
                throw new DecoderException("Unread menu data: " + buffer.readableBytes() + " bytes");
            }
            return menu;
        } finally {
            buffer.release();
        }
    }

    default ExtendedMenuType<T, byte[]> asMenuType() {
        return new ExtendedMenuType<>(this::createWithData, OPENING_DATA);
    }
}
