package com.aetherteam.aetherii.network.packet.serverbound;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** One transient timestamp per sender and payload. Invalid requests never consume the tick. */
final class OncePerTick {
    private final AttachmentType<Integer> lastTick;

    OncePerTick(CustomPacketPayload.Type<?> type) {
        this.lastTick = AttachmentRegistry.create(type.id().withSuffix("_last_tick"));
    }

    boolean accept(ServerPlayer sender) {
        int now = sender.level().getServer().getTickCount();
        Integer last = sender.getAttached(this.lastTick);
        if (last != null && last == now) return false;
        sender.setAttached(this.lastTick, now);
        return true;
    }
}
