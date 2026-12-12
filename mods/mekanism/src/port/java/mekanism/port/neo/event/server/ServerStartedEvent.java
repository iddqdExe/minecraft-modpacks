package mekanism.port.neo.event.server;

import net.minecraft.server.MinecraftServer;

public record ServerStartedEvent(MinecraftServer getServer) {}
