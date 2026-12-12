package com.aetherteam.aetherii.network.packet.serverbound;

import net.minecraft.server.level.ServerPlayer;
import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.item.components.AetherIIDataComponents;
import com.aetherteam.aetherii.item.miscellaneous.CompanionItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

public record DiscardCompanionPacket(int entityID, ItemStack carriedStack) implements CustomPacketPayload {
    public static final Type<DiscardCompanionPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(AetherII.MODID, "discard_companion"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DiscardCompanionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, DiscardCompanionPacket::entityID,
            ItemStack.STREAM_CODEC, DiscardCompanionPacket::carriedStack,
            DiscardCompanionPacket::new);

    @Override
    public Type<DiscardCompanionPacket> type() {
        return TYPE;
    }

    public static void handleServer(DiscardCompanionPacket payload, ServerPlayer player) {
        if (player.hasInfiniteMaterials() && player.containerMenu instanceof InventoryMenu
                && player.level().getEntity(payload.entityID()) instanceof LivingEntity companion
                && companion instanceof OwnableEntity owned && owned.getOwner() == player
                && companion.getAttachedOrCreate(AetherIIDataAttachments.COMPANION)
                && payload.carriedStack().getItem() instanceof CompanionItem bell
                && bell.getCompanionType() == companion.getType()
                && CompanionItem.UUIDsMatch(payload.carriedStack(), companion)) {
            // Данные сущности создаёт сервер, а не стек из сообщения клиента.
            ItemStack stack = CompanionItem.getMatchingStack(player, companion);
            var tag = CompanionItem.removeCompanion(companion, player);
            if (!stack.isEmpty()) stack.set(AetherIIDataComponents.COMPANION_NBT, tag);
        }
    }
}
