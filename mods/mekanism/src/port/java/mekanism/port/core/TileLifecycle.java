package mekanism.port.core;

import mekanism.common.tile.base.TileEntityUpdateable;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;

/** Fabric различает удаление блока и выгрузку чанка. Передатчику нужна доля сети только во втором случае. */
public final class TileLifecycle {
    private TileLifecycle() {}

    public static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((tile, level) -> {
            if (tile instanceof TileEntityUpdateable mekanismTile) mekanismTile.onLoad();
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            for (var tile : chunk.getBlockEntities().values()) {
                if (tile instanceof TileEntityUpdateable mekanismTile) mekanismTile.onChunkUnloaded();
            }
        });
    }
}
