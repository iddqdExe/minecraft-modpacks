package rearth.oritech.port.neo.network.handling;

import java.util.concurrent.CompletableFuture;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** Контекст обработки пакета, как IPayloadContext NeoForge. Обработчики Fabric уже идут в главном потоке. */
public interface IPayloadContext {
    Player player();

    void reply(CustomPacketPayload payload);

    default CompletableFuture<Void> enqueueWork(Runnable task) {
        task.run();
        return CompletableFuture.completedFuture(null);
    }
}
