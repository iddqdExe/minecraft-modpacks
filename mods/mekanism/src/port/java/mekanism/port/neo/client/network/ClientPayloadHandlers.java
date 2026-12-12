package mekanism.port.neo.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.network.registration.PayloadRegistrar;

/** Подключает клиентские обработчики, собранные PayloadRegistrar. Вызывать из ClientModInitializer. */
public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {
    }

    public static void registerAll() {
        ItemHooks.clientRegistries(() -> {
            var level = Minecraft.getInstance().level;
            return level == null ? null : level.registryAccess();
        });
        for (var handler : PayloadRegistrar.clientConfigurationHandlers()) {
            registerConfiguration(handler);
        }
        for (var handler : PayloadRegistrar.clientHandlers()) {
            register(handler);
        }
    }

    private static <T extends CustomPacketPayload> void register(PayloadRegistrar.ClientHandler<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(handler.type(), (payload, context) ->
                handler.handler().handle(payload, IPayloadContext.of(context.player(), context.responseSender())));
    }

    private static <T extends CustomPacketPayload> void registerConfiguration(PayloadRegistrar.ClientHandler<T> handler) {
        ClientConfigurationNetworking.registerGlobalReceiver(handler.type(), (payload, context) ->
                context.client().execute(() -> handler.handler().handle(payload, IPayloadContext.of(null, context.responseSender()))));
    }
}
