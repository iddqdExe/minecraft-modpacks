package mekanism.port.neo.common.util;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;
import java.util.stream.Stream;

public final class NeoForgeExtraCodecs {
    private NeoForgeExtraCodecs() {}

    public static <V> MapCodec<V> withAlternative(MapCodec<V> primary, MapCodec<V> alternate) {
        return Codec.mapEither(primary, alternate).xmap(value -> value.map(first -> first, second -> second), Either::left);
    }

    public static <V> MapCodec<V> optionalFieldAlwaysWrite(Codec<V> codec, String field, V fallback) {
        return codec.optionalFieldOf(field).xmap(value -> value.orElse(fallback), Optional::of);
    }

    // Алиас применим только при отсутствии основного ключа, без маскировки ошибки его значения.
    public static <V> MapCodec<V> aliasedFieldOf(Codec<V> codec, String key, String alias) {
        return new MapCodec<>() {
            @Override public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.of(key, alias).map(ops::createString);
            }
            @Override public <T> DataResult<V> decode(DynamicOps<T> ops, MapLike<T> input) {
                String name = input.get(key) == null && input.get(alias) != null ? alias : key;
                return codec.fieldOf(name).decode(ops, input);
            }
            @Override public <T> RecordBuilder<T> encode(V value, DynamicOps<T> ops, RecordBuilder<T> out) {
                return codec.fieldOf(key).encode(value, ops, out);
            }
        };
    }
}
