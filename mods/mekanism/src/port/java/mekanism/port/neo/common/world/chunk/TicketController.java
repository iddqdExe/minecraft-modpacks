package mekanism.port.neo.common.world.chunk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Билеты Mekanism не пересекаются с /forceload. В мире сохраняются владельцы, а не временные
 * ванильные билеты. Для одного чанка хватает одного билета, независимо от числа устройств.
 * Принудительный спавн без игрока поблизости ванильными билетами не поддерживается.
 */
public final class TicketController {
    private static final int RADIUS = 2;
    private final TicketType type = new TicketType(0,
            TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    private final Identifier id;
    private final LoadingValidationCallback validator;
    private final SavedDataType<Tickets> saved;

    public TicketController(Identifier id, LoadingValidationCallback validator) {
        this.id = id;
        this.validator = validator;
        this.saved = new SavedDataType<>(id, Tickets::new, Tickets.CODEC, null);
    }

    void register() {
        Registry.register(BuiltInRegistries.TICKET_TYPE, id, type);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                Tickets data = level.getDataStorage().get(saved);
                if (data != null) {
                    var blocks = new HashMap<BlockPos, TicketSet>();
                    for (var entry : data.entries) {
                        blocks.computeIfAbsent(entry.owner, ignored -> new TicketSet()).chunks(entry.spawning).add(entry.chunk);
                    }
                    for (long chunk : data.counts.keySet().toLongArray()) {
                        level.getChunkSource().addTicketWithRadius(type, ChunkPos.unpack(chunk), RADIUS);
                    }
                    validator.validateTickets(level, new TicketHelper(this, level, blocks));
                }
            }
        });
    }

    public boolean forceChunk(ServerLevel world, BlockPos owner, int x, int z, boolean add, boolean spawning) {
        Tickets data = world.getDataStorage().computeIfAbsent(saved);
        long packed = ChunkPos.pack(x, z);
        var entry = new Entry(owner.immutable(), packed, spawning);
        if (add) {
            if (!data.entries.add(entry)) return false;
            if (data.counts.addTo(packed, 1) == 0) {
                world.getChunkSource().addTicketWithRadius(type, new ChunkPos(x, z), RADIUS);
            }
        } else {
            if (!data.entries.remove(entry)) return false;
            if (data.counts.addTo(packed, -1) == 1) {
                data.counts.remove(packed);
                world.getChunkSource().removeTicketWithRadius(type, new ChunkPos(x, z), RADIUS);
            }
        }
        data.setDirty();
        return true;
    }

    private record Entry(BlockPos owner, long chunk, boolean spawning) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("owner").forGetter(Entry::owner),
                Codec.LONG.fieldOf("chunk").forGetter(Entry::chunk),
                Codec.BOOL.fieldOf("natural_spawning").forGetter(Entry::spawning)
        ).apply(instance, Entry::new));
    }

    private static final class Tickets extends SavedData {
        static final Codec<Tickets> CODEC = Entry.CODEC.listOf().xmap(Tickets::new, data -> List.copyOf(data.entries));
        final Set<Entry> entries = new HashSet<>();
        final Long2IntOpenHashMap counts = new Long2IntOpenHashMap();

        Tickets() {}

        Tickets(List<Entry> saved) {
            entries.addAll(saved);
            for (var entry : entries) counts.addTo(entry.chunk, 1);
        }
    }
}
