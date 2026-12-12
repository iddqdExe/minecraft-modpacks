package rearth.oritech.port.neo.registries;


import net.minecraft.core.WritableRegistry;import com.mojang.datafixers.util.Either;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/**
 * Ссылка на запись реестра, которая появится при регистрации, как DeferredHolder NeoForge.
 * До регистрации {@link #get()} падает; после — методы Holder идут к записи реестра.
 * В 26.3 интерфейс Holder запечатан (sealed), поэтому сам Holder отдаёт {@link #getDelegate()}.
 */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    protected final ResourceKey<R> key;
    private Holder<R> holder;

    protected DeferredHolder(ResourceKey<R> key) {
        this.key = Objects.requireNonNull(key);
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> registryKey, Identifier valueName) {
        return create(ResourceKey.create(registryKey, valueName));
    }

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) {
        return new DeferredHolder<>(key);
    }

    /** Привязка к записи после регистрации (вызывает DeferredRegister). */
    void bind(Holder<R> registered) {
        this.holder = registered;
    }

    protected Holder<R> holder() {
        if (holder == null) {
            var registry = RegistryLookup.lookup(key.registryKey());
            if (registry != null) {
                registry.get(key).ifPresent(reference -> holder = reference);
            }
            if (holder == null) {
                throw new IllegalStateException("Registry entry " + key + " is not registered yet");
            }
        }
        return holder;
    }

    @SuppressWarnings("unchecked")
    public T value() {
        return (T) holder().value();
    }

    @Override
    public T get() {
        return value();
    }

    public Optional<T> asOptional() {
        return isBound() ? Optional.of(value()) : Optional.empty();
    }

    public Identifier getId() {
        return key.identifier();
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    public boolean isBound() {
        try {
            return holder().isBound();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public boolean areComponentsBound() {
        return holder().areComponentsBound();
    }

    public DataComponentMap components() {
        return holder().components();
    }

    public boolean is(Identifier id) {
        return id.equals(key.identifier());
    }

    public boolean is(ResourceKey<R> other) {
        return other.equals(key);
    }

    public boolean is(Predicate<ResourceKey<R>> filter) {
        return filter.test(key);
    }

    public boolean is(TagKey<R> tag) {
        return holder().is(tag);
    }

    public boolean is(Holder<R> other) {
        return holder().is(other);
    }

    public Stream<TagKey<R>> tags() {
        return holder().tags();
    }

    public Either<ResourceKey<R>, R> unwrap() {
        return Either.left(key);
    }

    public Optional<ResourceKey<R>> unwrapKey() {
        return Optional.of(key);
    }

    public Holder.Kind kind() {
        return Holder.Kind.REFERENCE;
    }

    public boolean canSerializeIn(HolderOwner<R> owner) {
        return holder().canSerializeIn(owner);
    }

    /**
     * Настоящий Holder реестра. До регистрации для реестров без «встроенных» holder'ов (звуки,
     * компоненты и т. п.) отдаёт ссылку, которую реестр потом привяжет к значению — как
     * DeferredHolder NeoForge, который сам был Holder. Для блоков и предметов — только после регистрации.
     */
    public Holder<R> getDelegate() {
        if (holder == null) {
            var registry = RegistryLookup.lookup(key.registryKey());
            if (registry != null && registry.get(key).isEmpty() && registry instanceof WritableRegistry<R> writable) {
                holder = writable.createRegistrationLookup().getOrThrow(key);
            }
        }
        return holder();
    }

    public boolean equals(Object obj) {
        return this == obj || obj instanceof DeferredHolder<?, ?> other && key.equals(other.key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "DeferredHolder{" + key + "}";
    }

    /** Поиск реестра по ключу: встроенные реестры Minecraft и реестры порта (типы жидкостей). */
    static final class RegistryLookup {
        private RegistryLookup() {
        }

        @SuppressWarnings("unchecked")
        static <R> Registry<R> lookup(ResourceKey<? extends Registry<R>> registryKey) {
            var custom = NeoForgeRegistries.byKey(registryKey);
            if (custom != null) {
                return custom;
            }
            return (Registry<R>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        }
    }
}
