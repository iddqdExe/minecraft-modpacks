package mekanism.port.neo.registries.holdersets;

import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;

/** Союз с отложенным чтением тегов. Одни и те же элементы из разных тегов учитываем один раз. */
public final class OrHolderSet<T> extends HolderSet.ListBacked<T> {
    private final List<HolderSet<T>> components;

    public OrHolderSet(List<HolderSet<T>> components) {
        this.components = List.copyOf(components);
    }

    public List<HolderSet<T>> getComponents() {
        return components;
    }

    @Override
    protected List<Holder<T>> contents() {
        return components.stream().flatMap(HolderSet::stream).distinct().toList();
    }

    @Override
    public boolean contains(Holder<T> holder) {
        return components.stream().anyMatch(set -> set.contains(holder));
    }

    @Override
    public boolean isBound() {
        return components.stream().allMatch(HolderSet::isBound);
    }

    @Override
    public boolean canSerializeIn(HolderOwner<T> owner) {
        return components.stream().allMatch(set -> set.canSerializeIn(owner));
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
