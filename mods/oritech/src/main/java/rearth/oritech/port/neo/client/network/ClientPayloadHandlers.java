package rearth.oritech.port.neo.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import rearth.oritech.port.neo.network.handling.IPayloadContext;
import rearth.oritech.port.neo.network.registration.PayloadRegistrar;

/** Подключает клиентские обработчики, собранные PayloadRegistrar. Вызывать из ClientModInitializer. */
public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {
    }

    public static void registerAll() {
        for (var handler : PayloadRegistrar.clientHandlers()) {
            register(handler);
        }
    }

    private static <T extends CustomPacketPayload> void register(PayloadRegistrar.ClientHandler<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(handler.type(), (payload, context) -> handler.handler().handle(payload, new IPayloadContext() {
            @Override
            public Player player() {
                return context.player();
            }

            @Override
            public void reply(CustomPacketPayload reply) {
                context.responseSender().sendPacket(reply);
            }
        }));
    }
}
