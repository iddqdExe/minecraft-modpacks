package rearth.oritech.port.neo.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Отправка пакетов с клиента на сервер. Вызывается только на клиенте. */
public final class ClientPacketDistributor {
    private ClientPacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... payloads) {
        ClientPlayNetworking.send(payload);
        for (var extra : payloads) {
            ClientPlayNetworking.send(extra);
        }
    }
}
