package mekanism.port.neo.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import mekanism.port.neo.server.ServerLifecycleHooks;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/** Отправка пакетов, как PacketDistributor NeoForge, поверх Fabric Networking. */
public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        send(player, payload, payloads);
    }

    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos chunk, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        for (var player : PlayerLookup.tracking(level, chunk)) {
            send(player, payload, payloads);
        }
    }

    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        for (var player : PlayerLookup.tracking(entity)) {
            send(player, payload, payloads);
        }
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        sendToPlayersTrackingEntity(entity, payload, payloads);
        if (entity instanceof ServerPlayer player) {
            send(player, payload, payloads);
        }
    }

    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        for (var player : PlayerLookup.level(level)) {
            send(player, payload, payloads);
        }
    }

    public static void sendToAllPlayers(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("Cannot broadcast packets without an active server");
        sendToAllPlayers(server, payload, payloads);
    }

    public static void sendToAllPlayers(MinecraftServer server, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        for (var player : PlayerLookup.all(server)) {
            send(player, payload, payloads);
        }
    }

    private static void send(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... payloads) {
        if (ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
        for (var extra : payloads) {
            if (ServerPlayNetworking.canSend(player, extra.type())) {
                ServerPlayNetworking.send(player, extra);
            }
        }
    }
}
