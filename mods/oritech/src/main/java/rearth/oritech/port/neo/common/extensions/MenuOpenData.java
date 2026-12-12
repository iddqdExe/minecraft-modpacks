package rearth.oritech.port.neo.common.extensions;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Данные открытия меню. Сервер пишет их в буфер, как в NeoForge, а клиенту они едут массивом байт
 * через ExtendedMenuType Fabric; клиент читает их буфером со своими реестрами.
 */
public record MenuOpenData(byte[] bytes) {
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuOpenData> STREAM_CODEC = ByteBufCodecs.BYTE_ARRAY
            .map(MenuOpenData::new, MenuOpenData::bytes)
            .cast();

    public static MenuOpenData write(RegistryAccess registries, Consumer<RegistryFriendlyByteBuf> writer) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            writer.accept(buf);
            var bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new MenuOpenData(bytes);
        } finally {
            buf.release();
        }
    }

    public RegistryFriendlyByteBuf reader(RegistryAccess registries) {
        return new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), registries);
    }
}
