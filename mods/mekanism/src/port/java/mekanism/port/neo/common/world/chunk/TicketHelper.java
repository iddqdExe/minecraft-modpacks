package mekanism.port.neo.common.world.chunk;

import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Снимок для проверки. Изменения билетов во время обхода не меняют сам снимок. */
public record TicketHelper(TicketController controller, ServerLevel level, Map<BlockPos, TicketSet> getBlockTickets) {
    public Map<UUID, TicketSet> getEntityTickets() {
        // Контроллеры Mekanism выдают билеты только от имени блоков.
        return Map.of();
    }

    public void removeTicket(BlockPos pos, long chunk, boolean spawning) {
        controller.forceChunk(level, pos, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, spawning);
    }

    public void removeAllTickets(BlockPos pos) {
        var set = getBlockTickets.get(pos);
        if (set != null) {
            for (long chunk : set.normal()) removeTicket(pos, chunk, false);
            for (long chunk : set.naturalSpawning()) removeTicket(pos, chunk, true);
        }
    }
}
