package mekanism.port.neo.common.world.chunk;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

public record TicketSet(LongSet normal, LongSet naturalSpawning) {
    TicketSet() {
        this(new LongOpenHashSet(), new LongOpenHashSet());
    }

    LongSet chunks(boolean spawning) {
        return spawning ? naturalSpawning : normal;
    }
}
