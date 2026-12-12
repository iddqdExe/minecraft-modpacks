package com.aetherteam.aetherii.network.packet.serverbound;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.entity.passive.MountableAetherAnimal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public record MountJumpedPacket(int entityID) implements CustomPacketPayload {
    public static final Type<MountJumpedPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(AetherII.MODID, "mount_jumped"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MountJumpedPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, MountJumpedPacket::entityID,
            MountJumpedPacket::new
    );

    @Override
    public Type<MountJumpedPacket> type() {
        return TYPE;
    }

    public static void handleServer(MountJumpedPacket payload, ServerPlayer player) {
        if (player.getVehicle() instanceof MountableAetherAnimal mount && mount.getId() == payload.entityID()
                && mount.getControllingPassenger() == player
                && mount.isLocalInstanceAuthoritative() && !mount.isJumping()) {
            mount.setMountJumping(true);
            mount.setEntityOnGround(false);
        }
    }
}
