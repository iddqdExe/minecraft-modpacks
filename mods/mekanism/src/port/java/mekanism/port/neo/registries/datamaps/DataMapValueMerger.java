package mekanism.port.neo.registries.datamaps;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

@FunctionalInterface
public interface DataMapValueMerger<R, T> {
    T merge(Registry<R> registry, Either<TagKey<R>, ResourceKey<R>> first, T previous,
            Either<TagKey<R>, ResourceKey<R>> second, T addition);

    static <R, T> DataMapValueMerger<R, T> defaultMerger() {
        return (registry, first, previous, second, addition) -> addition;
    }
}
