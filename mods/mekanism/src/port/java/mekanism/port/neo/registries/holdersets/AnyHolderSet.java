package mekanism.port.neo.registries.holdersets;

import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;

/** Все зарегистрированные элементы, включая те, что появились после создания правила. */
public final class AnyHolderSet<T> extends HolderSet.ListBacked<T> {
    private final Registry<T> registry;

    public AnyHolderSet(Registry<T> registry) {
        this.registry = registry;
    }

    @Override
    protected List<Holder<T>> contents() {
        return registry.listElements().<Holder<T>>map(holder -> holder).toList();
    }

    @Override
    public boolean contains(Holder<T> holder) {
        return holder.unwrapKey().map(registry::containsKey).orElse(false);
    }

    @Override
    public boolean isBound() {
        return true;
    }

    @Override
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
        return Either.right(contents());
    }

    @Override
    public Optional<TagKey<T>> unwrapKey() {
        return Optional.empty();
    }
}
