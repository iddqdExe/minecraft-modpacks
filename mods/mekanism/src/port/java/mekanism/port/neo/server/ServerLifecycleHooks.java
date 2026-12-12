package mekanism.port.neo.server;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

/** Сервер текущего мира для вызовов API, у которых нет уровня. */
public final class ServerLifecycleHooks {
    private static volatile @Nullable MinecraftServer current;

    private ServerLifecycleHooks() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> current = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (server == current) current = null;
        });
    }

    public static @Nullable MinecraftServer getCurrentServer() {
        return current;
    }
}
