package rearth.oritech.port.neo.registries.datamaps;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Значения всех data maps Oritech для клиента: ключ — {@link DataMapType#syncKey()}. */
public record DataMapSyncPayload(Map<String, Tag> maps) implements CustomPacketPayload {
    public static final Type<DataMapSyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("oritech", "data_maps"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DataMapSyncPayload> STREAM_CODEC = ByteBufCodecs
            .<RegistryFriendlyByteBuf, String, Tag, Map<String, Tag>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.TAG)
            .map(DataMapSyncPayload::new, DataMapSyncPayload::maps);

    @Override
    public Type<DataMapSyncPayload> type() {
        return TYPE;
    }
}
