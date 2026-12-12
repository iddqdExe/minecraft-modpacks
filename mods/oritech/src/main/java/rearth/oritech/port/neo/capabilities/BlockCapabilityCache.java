package rearth.oritech.port.neo.capabilities;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Кэш capability в позиции поверх BlockApiCache Fabric. Слушатель инвалидации NeoForge здесь не вызывается:
 * кэш Fabric сам сбрасывается при смене блока или блок-сущности, поэтому каждый {@link #getCapability()} актуален.
 */
public final class BlockCapabilityCache<T, C> {
    private final ServerLevel level;
    private final BlockPos pos;
    private final C context;
    private final BlockCapability.BlockApiCacheView<T, C> cache;

    private BlockCapabilityCache(BlockCapability<T, C> capability, ServerLevel level, BlockPos pos, C context) {
        this.level = level;
        this.pos = pos.immutable();
        this.context = context;
        this.cache = capability.createCache(level, this.pos);
    }

    public static <T, C> BlockCapabilityCache<T, C> create(BlockCapability<T, C> capability, ServerLevel level, BlockPos pos, C context) {
        return new BlockCapabilityCache<>(capability, level, pos, context);
    }

    public static <T, C> BlockCapabilityCache<T, C> create(BlockCapability<T, C> capability, ServerLevel level, BlockPos pos, C context,
                                                           BooleanSupplier isValid, Runnable invalidationListener) {
        return new BlockCapabilityCache<>(capability, level, pos, context);
    }

    @Nullable
    public T getCapability() {
        // Как BlockCapabilityCache NeoForge: в незагруженной позиции capability нет. BlockApiCache Fabric загрузил бы чанк.
        if (!level.isLoaded(pos)) return null;
        return cache.find(context);
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public C context() {
        return context;
    }
}
