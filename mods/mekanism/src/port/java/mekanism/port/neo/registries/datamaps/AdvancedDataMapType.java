package mekanism.port.neo.registries.datamaps;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public final class AdvancedDataMapType<R, T, VR extends DataMapValueRemover<R, T>> extends DataMapType<R, T> {
    private AdvancedDataMapType(Builder<T, R, VR> builder) {
        super(builder);
    }

    public static <R, T> Builder<T, R, DataMapValueRemover.Default<T, R>> builder(Identifier id,
            ResourceKey<Registry<R>> registry, Codec<T> codec) {
        return new Builder<>(id, registry, codec);
    }

    public static final class Builder<T, R, VR extends DataMapValueRemover<R, T>> extends DataMapType.Builder<T, R> {
        private Builder(Identifier id, ResourceKey<Registry<R>> registry, Codec<T> codec) {
            super(id, registry, codec);
        }

        @Override
        public Builder<T, R, VR> synced(Codec<T> codec, boolean mandatory) {
            super.synced(codec, mandatory);
            return this;
        }

        public Builder<T, R, VR> merger(DataMapValueMerger<R, T> merger) {
            this.merger = merger;
            return this;
        }

        public <V extends DataMapValueRemover<R, T>> Builder<T, R, V> remover(Codec<V> codec) {
            Builder<T, R, V> next = new Builder<>(id, registryKey, this.codec);
            next.networkCodec = networkCodec;
            next.mandatorySync = mandatorySync;
            next.merger = merger;
            next.remover = codec;
            return next;
        }

        @Override
        public AdvancedDataMapType<R, T, VR> build() { return new AdvancedDataMapType<>(this); }
    }
}
