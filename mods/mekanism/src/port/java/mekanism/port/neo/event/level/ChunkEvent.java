package mekanism.port.neo.event.level;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;

public interface ChunkEvent {
    record Load(LevelAccessor getLevel, ChunkAccess getChunk, boolean isNewChunk) implements ChunkEvent {}
    record Unload(LevelAccessor getLevel, ChunkAccess getChunk) implements ChunkEvent {}
}
