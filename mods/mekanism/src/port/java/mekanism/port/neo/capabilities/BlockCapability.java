package mekanism.port.neo.capabilities;

import java.util.function.Function;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Capability блока поверх поиска API Fabric: регистрация кладёт поставщика в {@link BlockApiLookup} Fabric
 * (его видят другие моды), запрос ищет там же и переводит найденное в тип Mekanism.
 */
public final class BlockCapability<T, C> {
    private final Binding<T, ?, C> binding;
    private boolean proxyable;

    private BlockCapability(Binding<T, ?, C> binding) {
        this.binding = binding;
    }

    public static <T, F, C> BlockCapability<T, C> of(BlockApiLookup<F, C> lookup, Function<F, T> fromFabric, Function<T, F> toFabric) {
        return new BlockCapability<>(new Binding<>(lookup, fromFabric, toFabric));
    }

    public static <T, C> BlockCapability<T, C> create(Identifier name, Class<T> type, Class<C> context) {
        return of(BlockApiLookup.get(name, type, context), Function.identity(), Function.identity());
    }

    public static <T> BlockCapability<T, @Nullable Direction> createSided(Identifier name, Class<T> type) {
        return create(name, type, Direction.class);
    }

    public static <T> BlockCapability<T, @Nullable Void> createVoid(Identifier name, Class<T> type) {
        return create(name, type, Void.class);
    }

    public Identifier name() {
        return binding.lookup().getId();
    }

    void setProxyable() {
        proxyable = true;
    }

    public boolean isProxyable() {
        return proxyable;
    }

    @Nullable
    public T getCapability(Level level, BlockPos pos, @Nullable C context) {
        return binding.find(level, pos, null, null, context);
    }

    @Nullable
    public T getCapability(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity blockEntity, @Nullable C context) {
        return binding.find(level, pos, state, blockEntity, context);
    }

    public <BE extends BlockEntity> void registerBlockEntity(BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {
        binding.registerBlockEntity(type, provider);
    }

    public void registerBlock(IBlockCapabilityProvider<T, C> provider, Block... blocks) {
        binding.registerBlock(provider, blocks);
    }

    BlockApiCacheView<T, C> createCache(ServerLevel level, BlockPos pos) {
        return binding.createCache(level, pos);
    }

    /** Поставщик для блоков без блок-сущности. */
    @FunctionalInterface
    public interface IBlockCapabilityProvider<T, C> {
        @Nullable
        T getCapability(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, C context);
    }

    interface BlockApiCacheView<T, C> {
        @Nullable
        T find(@Nullable C context);
    }

    private record Binding<T, F, C>(BlockApiLookup<F, C> lookup, Function<F, T> fromFabric, Function<T, F> toFabric) {
        @Nullable
        T find(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity blockEntity, @Nullable C context) {
            if (!level.isLoaded(pos)) return null;
            if (state == null) {
                state = level.getBlockState(pos);
            }
            if (blockEntity == null && state.hasBlockEntity()) {
                blockEntity = level.getBlockEntity(pos);
            }
            F found = lookup.find(level, pos, state, blockEntity, context);
            return found == null ? null : fromFabric.apply(found);
        }

        <BE extends BlockEntity> void registerBlockEntity(BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {
            lookup.registerForBlockEntity((BE blockEntity, C context) -> {
                T value = provider.getCapability(blockEntity, context);
                return value == null ? null : toFabric.apply(value);
            }, type);
        }

        void registerBlock(IBlockCapabilityProvider<T, C> provider, Block... blocks) {
            lookup.registerForBlocks((level, pos, state, blockEntity, context) -> {
                T value = provider.getCapability(level, pos, state, blockEntity, context);
                return value == null ? null : toFabric.apply(value);
            }, blocks);
        }

        BlockApiCacheView<T, C> createCache(ServerLevel level, BlockPos pos) {
            BlockApiCache<F, C> cache = BlockApiCache.create(lookup, level, pos);
            return context -> {
                F found = cache.find(context);
                return found == null ? null : fromFabric.apply(found);
            };
        }
    }
}
