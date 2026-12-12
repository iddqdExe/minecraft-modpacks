package mekanism.port.neo.event.server;

import net.minecraft.server.MinecraftServer;

public record ServerStoppedEvent(MinecraftServer getServer) {}
