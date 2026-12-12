package mekanism.port.neo.event.tick;

import net.minecraft.server.MinecraftServer;

public interface ServerTickEvent {
    record Pre(MinecraftServer getServer) implements ServerTickEvent {}
    record Post(MinecraftServer getServer) implements ServerTickEvent {}
}
