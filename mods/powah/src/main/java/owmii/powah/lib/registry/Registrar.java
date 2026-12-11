package owmii.powah.lib.registry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Замена DeferredRegister NeoForge для Fabric-порта. Записи объявляются в статических полях, как в оригинале,
 * а в реестр попадают одним вызовом {@link #register()} из ModInitializer — в порядке объявления.
 * Значение создаётся фабрикой один раз, при регистрации.
 */
public class Registrar<T> {
    private final Registry<T> registry;
    private final String namespace;
    private final List<Entry<? extends T>> entries = new ArrayList<>();
    private final Collection<Entry<? extends T>> entriesView = Collections.unmodifiableList(entries);
    private boolean registered;

    protected Registrar(Registry<T> registry, String namespace) {
        this.registry = registry;
        this.namespace = namespace;
    }

    public static <T> Registrar<T> create(Registry<T> registry, String namespace) {
        return new Registrar<>(registry, namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public <I extends T> Entry<I> register(String name, Supplier<? extends I> factory) {
        return register(name, key -> factory.get());
    }

    public <I extends T> Entry<I> register(String name, Function<ResourceKey<T>, ? extends I> factory) {
        if (registered) {
            throw new IllegalStateException("Registrar " + registry.key() + " already registered, can't add " + name);
        }
        var key = ResourceKey.create(registry.key(), Identifier.fromNamespaceAndPath(namespace, name));
        var entry = new Entry<I>(key, factory);
        entries.add(entry);
        return entry;
    }

    /** Записи в порядке объявления, как DeferredRegister#getEntries. */
    public Collection<Entry<? extends T>> getEntries() {
        return entriesView;
    }

    /** Создаёт значения и кладёт их в реестр. Вызывается один раз из ModInitializer. */
    public void register() {
        if (registered) {
            throw new IllegalStateException("Registrar " + registry.key() + " already registered");
        }
        registered = true;
        for (var entry : entries) {
            entry.registerInto(registry);
        }
    }

    public static final class Entry<I> implements Supplier<I> {
        private final ResourceKey<?> key;
        private final Function<?, ? extends I> factory;
        private I value;

        private Entry(ResourceKey<?> key, Function<?, ? extends I> factory) {
            this.key = key;
            this.factory = factory;
        }

        @SuppressWarnings("unchecked")
        private <T> void registerInto(Registry<T> registry) {
            var typedKey = (ResourceKey<T>) key;
            var created = ((Function<ResourceKey<T>, ? extends I>) factory).apply(typedKey);
            this.value = Objects.requireNonNull(created, () -> "Factory returned null for " + key);
            Registry.register(registry, typedKey, (T) created);
        }

        @Override
        public I get() {
            if (value == null) {
                throw new IllegalStateException("Registry entry " + key + " is not registered yet");
            }
            return value;
        }

        public Identifier getId() {
            return key.identifier();
        }

        @SuppressWarnings("unchecked")
        public <T> ResourceKey<T> key() {
            return (ResourceKey<T>) key;
        }
    }

    /** Аналог DeferredRegister.Blocks: свойства блока получают id до вызова фабрики. */
    public static final class Blocks extends Registrar<Block> {
        private Blocks(String namespace) {
            super(BuiltInRegistries.BLOCK, namespace);
        }

        public <B extends Block> Entry<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> factory) {
            return register(name, key -> factory.apply(BlockBehaviour.Properties.of().setId(key)));
        }
    }

    /** Аналог DeferredRegister.Items: свойства предмета получают id до вызова фабрики. */
    public static final class Items extends Registrar<Item> {
        private Items(String namespace) {
            super(BuiltInRegistries.ITEM, namespace);
        }

        public <I extends Item> Entry<I> registerItem(String name, Function<Item.Properties, ? extends I> factory) {
            return register(name, key -> factory.apply(new Item.Properties().setId(key)));
        }
    }
}
