package rearth.oritech.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Порт: NeoForge вызывает onLoad из тика уровня (freshBlockEntities), когда чанк уже загружен. Событие Fabric
 * BLOCK_ENTITY_LOAD срабатывает посреди загрузки чанка, а server.execute на главном потоке выполняет задачу сразу:
 * чтение соседей оттуда ждёт тот же чанк вечно. Поэтому блок-сущности копятся здесь и разбираются в начале тика уровня.
 */
public final class MachineLoadQueue {
    private static final List<BlockEntity> PENDING = new ArrayList<>();

    private MachineLoadQueue() {
    }

    public static void enqueue(BlockEntity blockEntity) {
        PENDING.add(blockEntity);
    }

    public static void process(ServerLevel level) {
        if (PENDING.isEmpty()) return;
        var ready = new ArrayList<BlockEntity>();
        PENDING.removeIf(blockEntity -> {
            if (blockEntity.isRemoved() || blockEntity.getLevel() == null) return true;
            if (blockEntity.getLevel() != level || !level.isLoaded(blockEntity.getBlockPos())) return false;
            ready.add(blockEntity);
            return true;
        });
        for (var blockEntity : ready) {
            if (blockEntity instanceof MachineControllerLifecycle lifecycle) lifecycle.onLoad();
        }
    }

    public static void clear() {
        PENDING.clear();
    }
}
