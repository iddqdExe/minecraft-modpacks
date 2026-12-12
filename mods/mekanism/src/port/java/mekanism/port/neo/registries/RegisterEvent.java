package mekanism.port.neo.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Ключ завершившейся регистрации. */
public record RegisterEvent(ResourceKey<? extends Registry<?>> getRegistryKey) {}
