package mekanism.port.core;

import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import mekanism.common.tile.component.TileComponentConfig;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Только уведомления соседей Fabric объединяются. Сброс кэшей Mekanism остаётся отдельным для каждого типа. */
public final class SideNotifications {
    private static final ScopedValue<Map<TileComponentConfig, EnumSet<Direction>>> BATCH = ScopedValue.newInstance();

    private SideNotifications() {}

    public static void batch(Runnable change) {
        var pending = new IdentityHashMap<TileComponentConfig, EnumSet<Direction>>();
        ScopedValue.where(BATCH, pending).run(change);
        // Обратные вызовы соседей уже вне пакета и видят окончательную конфигурацию.
        pending.forEach((config, sides) -> sides.forEach(side -> notifyNeighbor(config, side)));
    }

    public static void changed(TileComponentConfig config, Direction side) {
        if (BATCH.isBound()) {
            BATCH.get().computeIfAbsent(config, ignored -> EnumSet.noneOf(Direction.class)).add(side);
        } else {
            notifyNeighbor(config, side);
        }
    }

    private static void notifyNeighbor(TileComponentConfig config, Direction side) {
        var tile = config.tile;
        if (tile.getLevel() instanceof ServerLevel level && !tile.isRemoved()) {
            var adjacent = tile.getBlockPos().relative(side);
            if (level.isLoaded(adjacent)) level.neighborChanged(adjacent, tile.getBlockState().getBlock(), null);
        }
    }
}
