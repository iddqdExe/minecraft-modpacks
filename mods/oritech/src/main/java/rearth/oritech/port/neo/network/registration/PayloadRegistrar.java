package rearth.oritech.port.neo.network.registration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import rearth.oritech.port.neo.network.handling.IPayloadContext;
import rearth.oritech.port.neo.network.handling.IPayloadHandler;

/**
 * Регистрация пакетов, как PayloadRegistrar NeoForge, поверх Fabric Networking. Типы пакетов и серверные
 * обработчики регистрируются сразу; клиентские копятся в {@link #clientHandlers()} и подключаются
 * из клиентского инициализатора (ClientPayloadHandlers).
 */
public final class PayloadRegistrar {
    private static final List<ClientHandler<?>> CLIENT_HANDLERS = new ArrayList<>();

    public PayloadRegistrar(String version) {
    }

    public PayloadRegistrar versioned(String version) {
        return this;
    }

    public PayloadRegistrar optional() {
        return this;
    }

    @SuppressWarnings("unchecked")
    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.handle(payload, new IPayloadContext() {
            @Override
            public Player player() {
                return context.player();
            }

            @Override
            public void reply(CustomPacketPayload reply) {
                context.responseSender().sendPacket(reply);
            }
        }));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        CLIENT_HANDLERS.add(new ClientHandler<>(type, handler));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        playToServer(type, codec, handler);
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        CLIENT_HANDLERS.add(new ClientHandler<>(type, handler));
        return this;
    }

    public static List<ClientHandler<?>> clientHandlers() {
        return Collections.unmodifiableList(CLIENT_HANDLERS);
    }

    public record ClientHandler<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {
    }
}
