package mekanism.port.neo.event;

import net.minecraft.core.RegistryAccess;

public record TagsUpdatedEvent(RegistryAccess getRegistries, boolean client) {}
