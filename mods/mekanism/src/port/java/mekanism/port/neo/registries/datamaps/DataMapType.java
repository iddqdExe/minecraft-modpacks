package mekanism.port.neo.registries.datamaps;

import com.mojang.serialization.Codec;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

/** Описание карты. Значения принадлежат конкретному экземпляру реестра загруженного мира. */
public class DataMapType<R, T> {
    private final Identifier id;
    private final ResourceKey<Registry<R>> registryKey;
    private final Codec<T> codec;
    private final @Nullable Codec<T> networkCodec;
    private final boolean mandatorySync;
    final DataMapValueMerger<R, T> merger;
    final @Nullable Codec<? extends DataMapValueRemover<R, T>> remover;

    public static <R, T> Builder<T, R> builder(Identifier id, ResourceKey<Registry<R>> registry, Codec<T> codec) {
        return new Builder<>(id, registry, codec);
    }

    protected DataMapType(Builder<T, R> builder) {
        id = builder.id;
        registryKey = builder.registryKey;
        codec = builder.codec;
        networkCodec = builder.networkCodec;
        mandatorySync = builder.mandatorySync;
        merger = builder.merger;
        remover = builder.remover;
    }

    public Identifier id() { return id; }
    public ResourceKey<Registry<R>> registryKey() { return registryKey; }
    public Codec<T> codec() { return codec; }
    public @Nullable Codec<T> networkCodec() { return networkCodec; }
    public boolean mandatorySync() { return mandatorySync; }

    public @Nullable T get(Holder<R> holder) {
        return DataMaps.get(this, holder);
    }

    public Map<ResourceKey<R>, T> getDataMap(net.minecraft.core.HolderLookup.RegistryLookup<R> registry) {
        return DataMaps.values(this, registry);
    }

    Identifier file() {
        Identifier key = registryKey.identifier();
        String folder = key.getNamespace().equals("minecraft") ? key.getPath() : key.getNamespace() + "/" + key.getPath();
        return id.withPath("data_maps/" + folder + "/" + id.getPath() + ".json");
    }

    public static class Builder<T, R> {
        final Identifier id;
        final ResourceKey<Registry<R>> registryKey;
        final Codec<T> codec;
        @Nullable Codec<T> networkCodec;
        boolean mandatorySync;
        DataMapValueMerger<R, T> merger = DataMapValueMerger.defaultMerger();
        @Nullable Codec<? extends DataMapValueRemover<R, T>> remover;

        Builder(Identifier id, ResourceKey<Registry<R>> registry, Codec<T> codec) {
            this.id = id;
            registryKey = registry;
            this.codec = codec;
        }

        public Builder<T, R> synced(Codec<T> codec, boolean mandatory) {
            networkCodec = codec;
            mandatorySync = mandatory;
            return this;
        }

        public DataMapType<R, T> build() { return new DataMapType<>(this); }
    }
}
