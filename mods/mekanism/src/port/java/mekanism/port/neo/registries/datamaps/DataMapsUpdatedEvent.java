package mekanism.port.neo.registries.datamaps;

import java.util.function.Consumer;
import mekanism.port.bus.api.Event;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Одно уведомление на реестр после публикации всех карт. */
public final class DataMapsUpdatedEvent extends Event {
    private final Registry<?> registry;

    DataMapsUpdatedEvent(Registry<?> registry) {
        this.registry = registry;
    }

    @SuppressWarnings("unchecked")
    public <R> void ifRegistry(ResourceKey<Registry<R>> key, Consumer<Registry<R>> listener) {
        if (key.equals(registry.key())) listener.accept((Registry<R>) registry);
    }
}
