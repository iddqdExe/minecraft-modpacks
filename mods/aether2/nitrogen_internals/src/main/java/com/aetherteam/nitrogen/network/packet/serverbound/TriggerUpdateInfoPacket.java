package com.aetherteam.nitrogen.network.packet.serverbound;

import com.aetherteam.nitrogen.Nitrogen;
import com.aetherteam.nitrogen.api.users.UserData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Requests a refresh of the sender’s own supporter information.
 */
public record TriggerUpdateInfoPacket(int playerID) implements CustomPacketPayload {
    public static final Type<TriggerUpdateInfoPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Nitrogen.MODID, "trigger_patreon_info_update"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TriggerUpdateInfoPacket> STREAM_CODEC = CustomPacketPayload.codec(
        TriggerUpdateInfoPacket::write,
        TriggerUpdateInfoPacket::decode);

    public void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(this.playerID());
    }

    public static TriggerUpdateInfoPacket decode(RegistryFriendlyByteBuf buffer) {
        int playerID = buffer.readInt();
        return new TriggerUpdateInfoPacket(playerID);
    }

    @Override
    public Type<TriggerUpdateInfoPacket> type() {
        return TYPE;
    }

    public static void execute(TriggerUpdateInfoPacket payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (player.getId() == payload.playerID() && UserData.Server.allowRefresh(player.getGameProfile().id())) {
            Nitrogen.playerLoggedIn(player);
        }
    }
}
