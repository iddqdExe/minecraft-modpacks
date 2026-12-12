package mekanism.port.neo.registries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import mekanism.port.neo.fluids.FluidType;
import mekanism.port.bus.api.IEventBus;
import mekanism.port.neo.attachment.AttachmentType;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;

/**
 * Отложенная регистрация, как DeferredRegister NeoForge. Записи объявляются в статических полях;
 * {@link #register()} ставит реестр в очередь, {@link #registerPending(IEventBus)} из ModInitializer регистрирует всё
 * в порядке реестров Minecraft (жидкости до блоков, блоки до предметов), как это делает NeoForge.
 */
public class DeferredRegister<T> {
    private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();

    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String namespace;
    private final List<Entry<T, ?>> entries = new ArrayList<>();
    private final List<DeferredHolder<T, ? extends T>> holders = new ArrayList<>();
    private boolean registered;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        this.registryKey = registryKey;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
        return new DeferredRegister<>(registry.key(), namespace);
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String namespace) {
        return new DeferredRegister<>(key, namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public static DataComponents createDataComponents(ResourceKey<Registry<DataComponentType<?>>> registryKey, String namespace) {
        return new DataComponents(registryKey, namespace);
    }

    public static Entities createEntities(String namespace) {
        return new Entities(namespace);
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> supplier) {
        return register(name, id -> supplier.get());
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Function<Identifier, ? extends I> factory) {
        if (registered) {
            throw new IllegalStateException("Cannot add " + name + " to " + registryKey + ": already registered");
        }
        var id = Identifier.fromNamespaceAndPath(namespace, name);
        DeferredHolder<T, I> holder = createHolder(registryKey, id);
        entries.add(new Entry<>(holder, factory));
        holders.add(holder);
        return holder;
    }

    protected <I extends T> DeferredHolder<T, I> createHolder(ResourceKey<? extends Registry<T>> registryKey, Identifier id) {
        return DeferredHolder.create(ResourceKey.create(registryKey, id));
    }

    public TagKey<T> createTagKey(String path) {
        return TagKey.create(registryKey, Identifier.fromNamespaceAndPath(namespace, path));
    }

    public Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    /** Ставит реестр в очередь на регистрацию. */
    public void register() {
        if (!PENDING.contains(this)) {
            PENDING.add(this);
        }
    }

    /** Совместимость с вызовом NeoForge {@code register(modEventBus)}: шина не нужна. */
    public void register(IEventBus ignoredBus) {
        register();
    }

    /** Регистрирует все поставленные в очередь реестры в порядке реестров Minecraft. */
    public static void registerPending(IEventBus bus) {
        var queue = new ArrayList<>(PENDING);
        PENDING.clear();
        queue.sort(Comparator.comparingInt(DeferredRegister::registryOrder));
        for (int i = 0; i < queue.size(); i++) {
            var register = queue.get(i);
            register.registerNow();
            if (i + 1 == queue.size() || !queue.get(i + 1).registryKey.equals(register.registryKey)) {
                bus.post(new RegisterEvent(register.registryKey));
            }
        }
    }

    private int registryOrder() {
        // Предметы и блоки Mekanism при конструировании читают свои типы компонентов.
        if (registryKey.equals(Registries.DATA_COMPONENT_TYPE)) return -4;
        if (registryKey.equals(NeoForgeRegistries.Keys.ATTACHMENT_TYPES)) return -3;
        if (registryKey.equals(NeoForgeRegistries.Keys.FLUID_TYPES)) return -2;
        if (NeoForgeRegistries.byKey(registryKey) != null) {
            return -1;
        }
        var registry = BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        return registry == null ? Integer.MAX_VALUE : ((Registry) BuiltInRegistries.REGISTRY).getId(registry);
    }

    private void registerNow() {
        if (registered) {
            return;
        }
        registered = true;
        var registry = DeferredHolder.RegistryLookup.lookup(registryKey);
        if (registry == null) {
            throw new IllegalStateException("Unknown registry " + registryKey);
        }
        for (var entry : entries) {
            entry.registerInto(registry);
        }
    }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() {
        return Collections.unmodifiableList(holders);
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    public String getNamespace() {
        return namespace;
    }

    private record Entry<T, I extends T>(DeferredHolder<T, I> holder, Function<Identifier, ? extends I> factory) {
        void registerInto(Registry<T> registry) {
            var value = factory.apply(holder.getId());
            if (value == null) {
                throw new IllegalStateException("Factory returned null for " + holder.getKey());
            }
            if (value instanceof FluidType fluidType) {
                FluidType.register(holder.getId(), fluidType);
            } else if (value instanceof AttachmentType<?> attachment) {
                attachment.bind(holder.getId());
            } else if (value instanceof EntityDataSerializer<?> serializer) {
                FabricEntityDataRegistry.register(holder.getId(), serializer);
            }
            Holder<T> registered = Registry.registerForHolder(registry, holder.getKey(), value);
            holder.bind(registered);
        }
    }

    public static class Blocks extends DeferredRegister<Block> {
        protected Blocks(String namespace) {
            super(Registries.BLOCK, namespace);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <B extends Block> DeferredBlock<B> register(String name, Function<Identifier, ? extends B> factory) {
            return (DeferredBlock<B>) super.register(name, factory);
        }

        @Override
        public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> supplier) {
            return register(name, id -> supplier.get());
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> factory, Supplier<BlockBehaviour.Properties> properties) {
            return register(name, id -> factory.apply(properties.get().setId(ResourceKey.create(Registries.BLOCK, id))));
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> factory, UnaryOperator<BlockBehaviour.Properties> properties) {
            return registerBlock(name, factory, () -> properties.apply(BlockBehaviour.Properties.of()));
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> factory) {
            return registerBlock(name, factory, BlockBehaviour.Properties::of);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, Supplier<BlockBehaviour.Properties> properties) {
            return registerBlock(name, Block::new, properties);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, UnaryOperator<BlockBehaviour.Properties> properties) {
            return registerBlock(name, Block::new, properties);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name) {
            return registerBlock(name, Block::new);
        }

        @Override
        @SuppressWarnings("unchecked")
        protected <I extends Block> DeferredBlock<I> createHolder(ResourceKey<? extends Registry<Block>> registryKey, Identifier id) {
            return DeferredBlock.createBlock(ResourceKey.create((ResourceKey<Registry<Block>>) registryKey, id));
        }
    }

    public static class Items extends DeferredRegister<Item> {
        protected Items(String namespace) {
            super(Registries.ITEM, namespace);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <I extends Item> DeferredItem<I> register(String name, Function<Identifier, ? extends I> factory) {
            return (DeferredItem<I>) super.register(name, factory);
        }

        @Override
        public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> supplier) {
            return register(name, id -> supplier.get());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Supplier<Item.Properties> properties) {
            return registerItem(name, props -> new BlockItem(block.get(), props.useBlockDescriptionPrefix()), properties);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, UnaryOperator<Item.Properties> properties) {
            return registerSimpleBlockItem(name, block, () -> properties.apply(new Item.Properties()));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) {
            return registerSimpleBlockItem(name, block, Item.Properties::new);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ? extends Block> block, Supplier<Item.Properties> properties) {
            return registerSimpleBlockItem(block.getId().getPath(), block, properties);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ? extends Block> block, UnaryOperator<Item.Properties> properties) {
            return registerSimpleBlockItem(block.getId().getPath(), block, properties);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredHolder<Block, ? extends Block> block) {
            return registerSimpleBlockItem(block.getId().getPath(), block);
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> factory, Supplier<Item.Properties> properties) {
            return register(name, id -> factory.apply(properties.get().setId(ResourceKey.create(Registries.ITEM, id))));
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> factory, UnaryOperator<Item.Properties> properties) {
            return registerItem(name, factory, () -> properties.apply(new Item.Properties()));
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> factory) {
            return registerItem(name, factory, Item.Properties::new);
        }

        public DeferredItem<Item> registerSimpleItem(String name, Supplier<Item.Properties> properties) {
            return registerItem(name, Item::new, properties);
        }

        public DeferredItem<Item> registerSimpleItem(String name, UnaryOperator<Item.Properties> properties) {
            return registerItem(name, Item::new, properties);
        }

        public DeferredItem<Item> registerSimpleItem(String name) {
            return registerItem(name, Item::new);
        }

        @Override
        @SuppressWarnings("unchecked")
        protected <I extends Item> DeferredItem<I> createHolder(ResourceKey<? extends Registry<Item>> registryKey, Identifier id) {
            return DeferredItem.createItem(ResourceKey.create((ResourceKey<Registry<Item>>) registryKey, id));
        }
    }

    public static class DataComponents extends DeferredRegister<DataComponentType<?>> {
        protected DataComponents(ResourceKey<Registry<DataComponentType<?>>> registryKey, String namespace) {
            super(registryKey, namespace);
        }

        public <D> DeferredHolder<DataComponentType<?>, DataComponentType<D>> registerComponentType(String name, UnaryOperator<DataComponentType.Builder<D>> builder) {
            return register(name, () -> builder.apply(DataComponentType.builder()).build());
        }
    }

    public static class Entities extends DeferredRegister<EntityType<?>> {
        protected Entities(String namespace) {
            super(Registries.ENTITY_TYPE, namespace);
        }

        public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> factory, MobCategory category) {
            return registerEntityType(name, factory, category, UnaryOperator.identity());
        }

        public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> factory, MobCategory category,
                                                                                                    UnaryOperator<EntityType.Builder<E>> builder) {
            return register(name, id -> builder.apply(EntityType.Builder.of(factory, category)).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        }
    }
}
