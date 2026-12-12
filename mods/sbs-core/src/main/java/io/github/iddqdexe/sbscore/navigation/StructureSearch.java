package io.github.iddqdexe.sbscore.navigation;

import com.google.common.cache.Cache;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** Только серверный тик. Генератору отдаём отдельные возможные старты, никогда не запрашиваем рельеф. */
final class StructureSearch {
	private static final int MAX_STARTS = 48;
	private static final int CHECKS_PER_TICK = 4;
	static final TicketType SEARCH = new TicketType(20, TicketType.FLAG_LOADING);
	record Key(Destination target, ChunkPos chunk) {}
	private record Candidate(ChunkPos chunk, StructurePlacement placement) {}

	private final ServerLevel level;
	private final BlockPos origin;
	private final Destination target;
	private final Set<Holder<Structure>> structures;
	private final PriorityQueue<Candidate> candidates;
	private boolean prepared;
	private int probes;
	private Key pending;
	private CompletableFuture<ChunkResult<ChunkAccess>> future;
	private BlockPos result;

	StructureSearch(ServerLevel level, BlockPos origin, Destination target) {
		this.level = level;
		this.origin = origin;
		this.target = target;
		structures = target.structures(level.registryAccess().lookupOrThrow(Registries.STRUCTURE));
		candidates = new PriorityQueue<>(Comparator.comparingDouble(c -> distanceSquared(c.chunk.getMiddleBlockPosition(0))));
	}

	private double distanceSquared(BlockPos pos) {
		double dx = pos.getX() - origin.getX();
		double dz = pos.getZ() - origin.getZ();
		return dx * dx + dz * dz;
	}

	private boolean inRange(BlockPos pos) {
		return distanceSquared(pos) <= target.radius * target.radius;
	}

	private boolean prepare() {
		var state = level.getChunkSource().getGeneratorState();
		Set<StructurePlacement> placements = new HashSet<>();
		for (var structure : structures) placements.addAll(state.getPlacementsForStructure(structure));
		for (var placement : placements) {
			if (placement instanceof ConcentricRingsStructurePlacement rings) {
				// getRingPositionsFor вызывает join. Если расчёт колец ещё идёт, вернёмся на следующем тике.
				var positions = state.ringPositions.get(rings);
				if (positions == null) continue;
				if (!positions.isDone()) {
					candidates.clear();
					return false;
				}
				for (var chunk : positions.getNow(null)) add(chunk, rings);
			} else if (placement instanceof RandomSpreadStructurePlacement spread) {
				// Одна возможная позиция на ячейку размещения, а не обход всех чанков в радиусе.
				int step = spread.spacing();
				var center = ChunkPos.containing(origin);
				int cells = Math.min(12, 1 + target.radius / (16 * step));
				for (int x = -cells; x <= cells; x++) {
					for (int z = -cells; z <= cells; z++) {
						add(spread.getPotentialStructureChunk(state.getLevelSeed(),
								center.x() + x * step, center.z() + z * step), spread);
					}
				}
			}
		}
		return true;
	}

	private void add(ChunkPos chunk, StructurePlacement placement) {
		if (inRange(chunk.getMiddleBlockPosition(0)) && level.getWorldBorder().isWithinBounds(chunk)) {
			candidates.add(new Candidate(chunk, placement));
		}
	}

	/** true — поиск закончен. При пустом результате в пределах бюджета ничего не нашли. */
	boolean advance(Cache<Key, Optional<BlockPos>> cache) {
		if (!prepared) {
			prepared = prepare();
			if (!prepared) return false;
		}
		if (future != null) {
			if (!future.isDone()) {
				keepStart();
				return false;
			}
			var loaded = future.getNow(null);
			future = null;
			if (!loaded.isSuccess()) throw new IllegalStateException(loaded.getError());
			var point = locate(loaded.orElse(null));
			cache.put(pending, point);
			if (accept(point)) return true;
		}

		var source = level.getChunkSource();
		for (int i = 0; i < CHECKS_PER_TICK; i++) {
			if (candidates.isEmpty() || probes >= MAX_STARTS) return true;
			var candidate = candidates.remove();
			var pos = candidate.chunk;
			if (!level.getWorldBorder().isWithinBounds(pos)
					|| !candidate.placement.isStructureChunk(source.getGeneratorState(), pos.x(), pos.z())) continue;
			pending = new Key(target, pos);
			var cached = cache.getIfPresent(pending);
			if (cached != null) {
				if (accept(cached)) return true;
				continue;
			}
			probes++;
			keepStart();
			future = source.getChunkFutureMainThread(pos.x(), pos.z(), ChunkStatus.STRUCTURE_STARTS, true);
			return false;
		}
		return false;
	}

	// Однотиковый UNKNOWN успевает истечь до ответа генератора. Наш билет не включает
	// симуляцию и не сохраняется. После отмены или ответа он сам истечёт за секунду.
	private void keepStart() {
		if (level.getWorldBorder().isWithinBounds(pending.chunk)) {
			level.getChunkSource().addTicket(new Ticket(SEARCH, ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS)),
					pending.chunk);
		}
	}

	private Optional<BlockPos> locate(ChunkAccess chunk) {
		for (var structure : structures) {
			var start = chunk.getStartForStructure(structure.value());
			if (start != null && start.isValid()) return Optional.ofNullable(target.waypoint(start));
		}
		return Optional.empty();
	}

	private boolean accept(Optional<BlockPos> point) {
		result = point.filter(this::inRange).filter(level::isInWorldBounds)
				.filter(level.getWorldBorder()::isWithinBounds).orElse(null);
		return result != null;
	}

	BlockPos result() {
		return result;
	}
}
