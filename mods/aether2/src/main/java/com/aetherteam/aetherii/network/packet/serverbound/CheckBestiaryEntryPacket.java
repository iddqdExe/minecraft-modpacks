package com.aetherteam.aetherii.network.packet.serverbound;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.attachment.player.GuidebookDiscoveryAttachment;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

public record CheckBestiaryEntryPacket(EntityType<?> entityType) implements CustomPacketPayload {
    public static final Type<CheckBestiaryEntryPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(AetherII.MODID, "check_bestiary_entry"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CheckBestiaryEntryPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ENTITY_TYPE),
            CheckBestiaryEntryPacket::entityType,
            CheckBestiaryEntryPacket::new);

    @Override
    public Type<CheckBestiaryEntryPacket> type() {
        return TYPE;
    }

    public static void handleServer(CheckBestiaryEntryPacket payload, ServerPlayer player) {
        GuidebookDiscoveryAttachment attachment = player.getAttached(AetherIIDataAttachments.GUIDEBOOK_DISCOVERY);
        if (attachment == null) return;
        boolean changed = false;
        for (var entry : attachment.getBestiaryEntries()) {
            if (entry.getEntityType().value() == payload.entityType()) changed |= entry.markVisibleAsViewed();
        }
        if (changed) attachment.syncTo(player);
    }
}
