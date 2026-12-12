package mekanism.port.neo.registries;

import com.mojang.serialization.Codec;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Переносит в Fabric оба кодека, включая отдельный формат сетевой синхронизации. */
public final class NewDatapackRegistryEvent {
    public <T> void worldRegistry(ResourceKey<Registry<T>> key, Codec<T> direct, Codec<T> network) {
        DynamicRegistries.registerSynced(key, direct, network);
    }

    public <T> void worldRegistry(Consumer<Builder<T>> configure) {
        Builder<T> builder = new Builder<>();
        configure.accept(builder);
        worldRegistry(builder.key, builder.codec, builder.networkCodec);
        RegistryBuilder<T> registry = new RegistryBuilder<>(builder.key);
        if (builder.configurator != null) builder.configurator.accept(registry);
        registry.observeDynamicRegistry();
    }

    public static final class Builder<T> {
        private ResourceKey<Registry<T>> key;
        private Codec<T> codec;
        private Codec<T> networkCodec;
        private Consumer<RegistryBuilder<T>> configurator;

        public Builder<T> key(ResourceKey<Registry<T>> key) {
            this.key = key;
            return this;
        }

        public Builder<T> codec(Codec<T> codec) {
            this.codec = codec;
            return this;
        }

        public Builder<T> networkCodec(Codec<T> codec) {
            networkCodec = codec;
            return this;
        }

        public Builder<T> configurator(Consumer<RegistryBuilder<T>> consumer) {
            configurator = consumer;
            return this;
        }
    }
}
