package mekanism.port.neo.registries;

import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Добавляет статический реестр в корневой реестр игры, при необходимости синхронизируя ID. */
public final class RegistryBuilder<T> {
    private final ResourceKey<Registry<T>> key;
    private boolean synced;

    public RegistryBuilder(ResourceKey<Registry<T>> key) {
        this.key = key;
    }

    public RegistryBuilder<T> sync(boolean enabled) {
        synced = enabled;
        return this;
    }

    public Registry<T> create() {
        var builder = FabricRegistryBuilder.create(key);
        if (synced) builder.attribute(RegistryAttribute.SYNCED);
        return builder.buildAndRegister();
    }
}
