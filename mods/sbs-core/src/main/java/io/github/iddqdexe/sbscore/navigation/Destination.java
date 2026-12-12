package io.github.iddqdexe.sbscore.navigation;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

enum Destination {
	FORTRESS("fortress", Level.NETHER, 2048),
	MONUMENT("monument", Level.OVERWORLD, 3072),
	OUTPOST("outpost", Level.OVERWORLD, 4096),
	VILLAGE("village", Level.OVERWORLD, 2048),
	SENTRY("sentry", ResourceKey.create(Registries.DIMENSION, Identifier.parse("aether_ii:aether_holy_isles")), 1536),
	STRONGHOLD("stronghold", Level.OVERWORLD, 6144),
	BASTION("bastion", Level.NETHER, 2048);

	private static final String KEY = "sbs_core:destination";
	// Центры колец из 12 рамок в локальных координатах шаблонов Stellarity 6.0.1.
	// Похожие пути portal_room_image и portal_room_nether_portal ведут к другим деталям.
	private static final Map<Identifier, BlockPos> STELLARITY_PORTALS = Map.of(
			Identifier.parse("stellarity:stronghold/portal_room"), new BlockPos(11, 8, 14),
			Identifier.parse("stellarity:stronghold/portal_room_alt"), new BlockPos(11, 8, 18),
			Identifier.parse("stellarity:stronghold/portal_room_alt_2"), new BlockPos(23, 13, 23));
	static final LodestoneTracker UNSET = new LodestoneTracker(Optional.empty(), false);
	private final String id;
	final ResourceKey<Level> dimension;
	final int radius;

	Destination(String id, ResourceKey<Level> dimension, int radius) {
		this.id = id;
		this.dimension = dimension;
		this.radius = radius;
	}

	Component title() {
		return Component.translatable("navigation.sbs_core." + id);
	}

	Component world() {
		return Component.translatable("navigation.sbs_core." + dimension.identifier().getPath());
	}

	static Destination read(ItemStack stack) {
		var tracker = stack.get(DataComponents.LODESTONE_TRACKER);
		// Ванильная привязка к магнетиту всегда имеет приоритет, даже на бывшем путевом компасе.
		if (tracker == null || tracker.tracked()) return null;
		var id = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(KEY, "");
		for (var target : values()) {
			if (target.id.equals(id)) return target;
		}
		return null;
	}

	static Destination switchTarget(ItemStack stack) {
		var current = read(stack);
		var next = current == null ? FORTRESS : values()[(current.ordinal() + 1) % values().length];
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, next.id));
		stack.set(DataComponents.LODESTONE_TRACKER, UNSET);
		return next;
	}

	Set<Holder<Structure>> structures(Registry<Structure> registry) {
		Set<Holder<Structure>> targets = new HashSet<>();
		switch (this) {
			case FORTRESS -> registry.get(BuiltinStructures.FORTRESS).ifPresent(targets::add);
			case BASTION -> registry.get(BuiltinStructures.BASTION_REMNANT).ifPresent(targets::add);
			case MONUMENT -> registry.get(BuiltinStructures.OCEAN_MONUMENT).ifPresent(targets::add);
			case OUTPOST -> {
				registry.get(BuiltinStructures.PILLAGER_OUTPOST).ifPresent(targets::add);
				// В сборке тег дополняют Dungeons and Taverns и Towns and Towers.
				registry.getTagOrEmpty(TagKey.create(Registries.STRUCTURE, Identifier.parse("minecraft:pillager_outpost")))
						.forEach(targets::add);
			}
			case VILLAGE -> registry.getTagOrEmpty(StructureTags.VILLAGE).forEach(targets::add);
			case SENTRY -> registry.get(Identifier.parse("aether_ii:sentry_ruins")).ifPresent(targets::add);
			// #eye_of_ender_located включает также nova_structures:end_castle в самом Энде.
			case STRONGHOLD -> {
				registry.get(BuiltinStructures.STRONGHOLD).ifPresent(targets::add);
				registry.get(Identifier.parse("stellarity:old_stronghold")).ifPresent(targets::add);
			}
		}
		return targets;
	}

	BlockPos waypoint(StructureStart start) {
		var pieces = start.getPieces();
		var first = pieces.getFirst();
		if (this == STRONGHOLD) {
			for (var piece : pieces) {
				// В ванильной крепости с залом по-прежнему указываем на стартовую лестницу.
				if (piece.getType() == StructurePieceType.STRONGHOLD_PORTAL_ROOM) return first.getBoundingBox().getCenter();
				if (piece instanceof PoolElementStructurePiece pool && pool.getElement() instanceof SinglePoolElement single) {
					var local = STELLARITY_PORTALS.get(single.getTemplateLocation());
					if (local == null) continue;
					var center = pool.getPosition().offset(local.rotate(pool.getRotation()));
					if (pool.getBoundingBox().isInside(center)) return center;
				}
			}
			return null;
		}
		if (this == MONUMENT && first.getType() == StructurePieceType.OCEAN_MONUMENT_BUILDING) {
			// Проём в generateEntranceWall: x=26..31, y=1..3, z=21 в локальных координатах.
			return first.getWorldPos(28, 2, 21).immutable();
		}
		if (this == SENTRY) {
			// На краю острова порт может построить вестибюль без лестницы и надземных руин.
			BlockPos lobby = null;
			BlockPos stairs = null;
			for (var piece : pieces) {
				if (!(piece instanceof TemplateStructurePiece template)) continue;
				var center = piece.getBoundingBox().getCenter();
				if (template.templateName.startsWith("aether_ii:sentry_ruins/surface_ruins/")) return center;
				if (template.templateName.equals("aether_ii:sentry_ruins/lobby")) lobby = center;
				if (template.templateName.equals("aether_ii:sentry_ruins/staircase")
						&& (stairs == null || stairs.getY() < center.getY())) stairs = center;
			}
			if (stairs != null) return stairs;
			if (lobby != null) return lobby;
		}
		// Перекрёсток крепости Незера, площадь деревни или башня.
		return first.getBoundingBox().getCenter();
	}
}
