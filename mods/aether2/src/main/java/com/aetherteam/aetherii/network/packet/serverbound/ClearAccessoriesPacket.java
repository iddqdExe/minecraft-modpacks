package com.aetherteam.aetherii.network.packet.serverbound;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public record ClearAccessoriesPacket() implements CustomPacketPayload {
    public static final Type<ClearAccessoriesPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(AetherII.MODID, "clear_accessories"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClearAccessoriesPacket> STREAM_CODEC = StreamCodec.unit(new ClearAccessoriesPacket());

    @Override
    public Type<ClearAccessoriesPacket> type() {
        return TYPE;
    }

    public static void handleServer(ClearAccessoriesPacket payload, ServerPlayer player) {
        if (player.isCreative() && player.isAlive()) {
            player.getAttachedOrCreate(AetherIIDataAttachments.ACCESSORIES).clearContent();
        }
    }
}
