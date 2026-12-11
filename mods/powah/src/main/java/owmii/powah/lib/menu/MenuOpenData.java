package owmii.powah.lib.menu;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Данные открытия меню. В NeoForge-версии меню читали их из FriendlyByteBuf; здесь сервер пишет их так же,
 * а клиенту они едут массивом байт через ExtendedMenuType Fabric. Классы меню остаются без изменений.
 */
public record MenuOpenData(byte[] bytes) {
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuOpenData> STREAM_CODEC = ByteBufCodecs.BYTE_ARRAY
            .map(MenuOpenData::new, MenuOpenData::bytes)
            .cast();

    public static MenuOpenData write(Consumer<FriendlyByteBuf> writer) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            writer.accept(buf);
            var bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new MenuOpenData(bytes);
        } finally {
            buf.release();
        }
    }

    /** Новый буфер для чтения с начала. */
    public FriendlyByteBuf reader() {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
    }
}
