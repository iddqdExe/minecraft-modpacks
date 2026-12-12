package mekanism.port.neo.event.level;

import net.minecraft.server.level.ServerLevel;

public record ChunkTicketLevelUpdatedEvent(ServerLevel getLevel, long getChunkPos, int getOldTicketLevel, int getNewTicketLevel) {}
