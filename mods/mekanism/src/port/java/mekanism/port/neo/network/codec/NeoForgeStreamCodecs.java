package mekanism.port.neo.network.codec;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public final class NeoForgeStreamCodecs {
    private NeoForgeStreamCodecs() {}

    public static <T extends Enum<T>> StreamCodec<FriendlyByteBuf, T> enumCodec(Class<T> type) {
        T[] entries = type.getEnumConstants();
        return StreamCodec.of((buf, value) -> buf.writeVarInt(value.ordinal()), buf -> {
            int id = buf.readVarInt();
            if (id < 0 || id >= entries.length) throw new DecoderException("Unknown " + type.getName() + " id " + id);
            return entries[id];
        });
    }
}
