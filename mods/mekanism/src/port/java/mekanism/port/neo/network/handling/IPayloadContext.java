package mekanism.port.neo.network.handling;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Контекст обработки пакета, как IPayloadContext NeoForge. Обработчики Fabric уже идут в главном потоке. */
public interface IPayloadContext {
    Player player();

    void reply(CustomPacketPayload payload);

    void disconnect(Component reason);

    static IPayloadContext of(@Nullable Player player, PacketSender sender) {
        return new IPayloadContext() {
            @Override
            public Player player() {
                if (player == null) throw new IllegalStateException("No player during configuration");
                return player;
            }

            @Override
            public void reply(CustomPacketPayload payload) {
                sender.sendPacket(payload);
            }

            @Override
            public void disconnect(Component reason) {
                sender.disconnect(reason);
            }
        };
    }

    default CompletableFuture<Void> enqueueWork(Runnable task) {
        task.run();
        return CompletableFuture.completedFuture(null);
    }
}
