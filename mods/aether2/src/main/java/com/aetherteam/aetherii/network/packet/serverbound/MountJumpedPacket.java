package com.aetherteam.aetherii.network.packet.serverbound;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.entity.passive.Moa;
import com.aetherteam.aetherii.entity.passive.MountableAetherAnimal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PlayerRideableJumping;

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
        if (!player.isAlive() || player.isSpectator()
                || !(player.getControlledVehicle() instanceof MountableAetherAnimal mount)
                || mount.getId() != payload.entityID() || !mount.isAlive() || mount.isJumping()
                || !(mount instanceof PlayerRideableJumping jumping) || !jumping.canJump()) return;

        if (mount instanceof Moa moa) {
            if (moa.isMountJumping() && moa.getJumpCooldown() > 0) return;
            moa.applyRiderJumpCost();
        }
        mount.setMountJumping(true);
        mount.setEntityOnGround(false);
    }
}
