package mekanism.port.neo.capabilities;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Fabric обновляет сам запрос BlockApiCache. Наблюдатели Mekanism дополнительно кэшируют извлечённые
 * контейнеры, поэтому им требуется уведомление о смене блока-сущности и настроек его сторон.
 */
public final class BlockCapabilityCache<T, C> {
    // Все вызовы идут в серверном потоке. Наблюдаем до удаления владельца или сборки кэша GC.
    private static final Map<ServerLevel, Map<BlockPos, List<Watch>>> WATCHES = new WeakHashMap<>();
    private static final ReferenceQueue<BlockCapabilityCache<?, ?>> EXPIRED = new ReferenceQueue<>();

    static {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((tile, level) -> invalidate(level, tile.getBlockPos()));
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((tile, level) -> invalidate(level, tile.getBlockPos()));
    }

    private static final class Watch extends WeakReference<BlockCapabilityCache<?, ?>> {
        final Map<BlockPos, List<Watch>> map;
        final BlockPos pos;

        Watch(BlockCapabilityCache<?, ?> cache) {
            super(cache, EXPIRED);
            map = WATCHES.computeIfAbsent(cache.level, ignored -> new HashMap<>());
            pos = cache.pos;
            map.computeIfAbsent(pos, ignored -> new ArrayList<>()).add(this);
        }
    }

    private static void collectExpired() {
        while (EXPIRED.poll() instanceof Watch watch) {
            var group = watch.map.get(watch.pos);
            if (group != null && group.remove(watch) && group.isEmpty()) watch.map.remove(watch.pos);
        }
    }

    public static void invalidate(ServerLevel level, BlockPos pos) {
        collectExpired();
        var map = WATCHES.get(level);
        if (map == null) return;
        var group = map.get(pos);
        if (group == null) return;
        // Обработчик может зарегистрировать новый кэш для той же позиции.
        for (var watch : List.copyOf(group)) {
            var cache = watch.get();
            if (cache == null || !cache.isValid.getAsBoolean()) {
                group.remove(watch);
            } else {
                cache.listener.run();
            }
        }
        if (group.isEmpty()) map.remove(pos, group);
    }

    private Runnable listener;
    private BooleanSupplier isValid;
    private boolean watching;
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
        var result = new BlockCapabilityCache<T, C>(capability, level, pos, context);
        result.isValid = isValid;
        result.listener = invalidationListener;
        return result;
    }

    @Nullable
    public T getCapability() {
        if (listener != null && !watching) {
            collectExpired();
            new Watch(this);
            watching = true;
        }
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
