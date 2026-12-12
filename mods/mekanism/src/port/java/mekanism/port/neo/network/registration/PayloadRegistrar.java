package mekanism.port.neo.network.registration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.network.handling.IPayloadHandler;

/**
 * Регистрация пакетов, как PayloadRegistrar NeoForge, поверх Fabric Networking. Типы пакетов и серверные
 * обработчики регистрируются сразу; клиентские копятся в {@link #clientHandlers()} и подключаются
 * из клиентского инициализатора (ClientPayloadHandlers).
 */
public final class PayloadRegistrar {
    private static final List<ClientHandler<?>> CLIENT_HANDLERS = new ArrayList<>();
    private static final List<ClientHandler<?>> CONFIGURATION_HANDLERS = new ArrayList<>();
    private final String version;

    public PayloadRegistrar(String version) {
        if (version.isBlank()) throw new IllegalArgumentException("Empty payload version");
        this.version = version;
    }

    public String version() {
        return version;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationToServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.serverboundConfiguration().register(type, codec);
        ServerConfigurationNetworking.registerGlobalReceiver(type, (payload, context) ->
                context.server().execute(() -> handler.handle(payload, IPayloadContext.of(null, context.responseSender()))));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar configurationToClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.clientboundConfiguration().register(type, codec);
        CONFIGURATION_HANDLERS.add(new ClientHandler<>(type, handler));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                handler.handle(payload, IPayloadContext.of(context.player(), context.responseSender())));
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

    public static List<ClientHandler<?>> clientConfigurationHandlers() {
        return Collections.unmodifiableList(CONFIGURATION_HANDLERS);
    }

    public record ClientHandler<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {
    }
}
