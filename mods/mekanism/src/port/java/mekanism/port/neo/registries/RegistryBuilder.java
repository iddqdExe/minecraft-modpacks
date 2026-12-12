package mekanism.port.neo.registries;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Добавляет статический реестр в корневой реестр игры, при необходимости синхронизируя ID. */
public final class RegistryBuilder<T> {
    private final ResourceKey<Registry<T>> key;
    private boolean synced;
    private ResourceKey<T> defaultKey;
    private Consumer<Registry<T>> onBake;

    public RegistryBuilder(ResourceKey<Registry<T>> key) {
        this.key = key;
    }

    public RegistryBuilder<T> sync(boolean enabled) {
        synced = enabled;
        return this;
    }

    public RegistryBuilder<T> defaultKey(ResourceKey<T> key) {
        defaultKey = key;
        return this;
    }

    public RegistryBuilder<T> onBake(Consumer<Registry<T>> consumer) {
        onBake = consumer;
        return this;
    }

    /** Реестры Fabric не подставляют значение по умолчанию при неизвестном ключе.
     *  Проверяем обязательную запись при загрузке мира и обновляем держатель, как только она создана. */
    void observeDynamicRegistry() {
        if (defaultKey == null) return;
        DynamicRegistrySetupCallback.EVENT.register(view -> view.getOptional(key).ifPresent(registry -> {
            if (onBake != null) {
                view.registerEntryAdded(key, (index, id, value) -> {
                    if (defaultKey.identifier().equals(id)) onBake.accept(registry);
                });
            }
        }));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var registry = server.registryAccess().lookupOrThrow(key);
            registry.getOrThrow(defaultKey);
            if (onBake != null) onBake.accept(registry);
        });
    }

    public Registry<T> create() {
        var builder = FabricRegistryBuilder.create(key);
        if (synced) builder.attribute(RegistryAttribute.SYNCED);
        return builder.buildAndRegister();
    }
}
