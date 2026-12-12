package com.aetherteam.aetherii.network.packet.serverbound;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.inventory.menu.GuidebookEquipmentMenu;
import com.aetherteam.aetherii.inventory.menu.provider.ExtraDataMenuProvider;
import com.aetherteam.aetherii.network.packet.clientbound.ClientGrabItemPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public record OpenGuidebookPacket(ItemStack carryStack) implements CustomPacketPayload {
    public static final Type<OpenGuidebookPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(AetherII.MODID, "open_guidebook"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuidebookPacket> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC,
            OpenGuidebookPacket::carryStack,
            OpenGuidebookPacket::new);

    @Override
    public Type<OpenGuidebookPacket> type() {
        return TYPE;
    }

    public static void handleServer(OpenGuidebookPacket payload, ServerPlayer player) {
        ItemStack carried = player.containerMenu.getCarried();
        if (player.isCreative()) {
            carried = payload.carryStack();
            if (!carried.isItemEnabled(player.level().enabledFeatures())
                    || (!carried.isEmpty() && carried.getCount() > carried.getMaxStackSize())) return;
        }
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.openMenu(new ExtraDataMenuProvider<>(
                (id, inventory, user) -> new GuidebookEquipmentMenu(id, inventory),
                (sp) -> -1,
                Component.translatable("gui.aether_ii.guidebook.equipment.title")));
        if (!carried.isEmpty()) {
            player.containerMenu.setCarried(carried);
            ServerPlayNetworking.send(player, new ClientGrabItemPacket(carried));
        }
    }
}
