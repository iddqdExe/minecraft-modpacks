package io.github.iddqdexe.sbscore.five;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Завершённые операции одной партии на весь сервер, включая другие измерения. */
public final class FiveProgress extends SavedData {
	private static final String OBJECTIVE = "tlr_tech";
	private static final ScoreHolder FIVE = ScoreHolder.forNameOnly("#five");
	private static final int INGOTS = 5;
	private static final Codec<FiveProgress> CODEC = Codec.unboundedMap(Identifier.CODEC, Codec.intRange(0, 1000))
			.xmap(FiveProgress::new, data -> data.counts);
	private static final SavedDataType<FiveProgress> TYPE = new SavedDataType<>(Identifier.parse("sbs_core:five"),
			() -> new FiveProgress(Map.of()), CODEC, null);

	private enum Stage {
		DISSOLVE("processing/iron/slurry/dirty/from_ore"),
		WASH("processing/iron/slurry/clean"),
		CRYSTAL("processing/iron/crystal/from_slurry"),
		SHARD("processing/iron/shard/from_crystal"),
		CLUMP("processing/iron/clump/from_shard"),
		CRUSH("processing/iron/dirty_dust/from_clump"),
		ENRICH("processing/iron/dust/from_dirty_dust"),
		// Электропечь и плавильные фабрики оборачивают ванильный тип smelting.
		SMELT("/mekanism_generated/processing/iron/ingot/from_dust_smelting");

		final Identifier recipe;

		Stage(String path) {
			recipe = Identifier.fromNamespaceAndPath("mekanism", path);
		}
	}

	private static final Map<Identifier, Stage> RECIPES = new HashMap<>();

	static {
		for (Stage stage : Stage.values()) RECIPES.put(stage.recipe, stage);
	}

	private final Map<Identifier, Integer> counts;

	private FiveProgress(Map<Identifier, Integer> saved) {
		counts = new HashMap<>(saved);
	}

	public static void completed(MinecraftServer server, Identifier recipe, int operations) {
		Stage stage = RECIPES.get(recipe);
		if (stage == null || operations <= 0) return;
		var progress = server.getDataStorage().computeIfAbsent(TYPE);
		progress.advance(stage, operations, server);
	}

	private int count(Stage stage) {
		return counts.getOrDefault(stage.recipe, 0);
	}

	private void advance(Stage stage, int operations, MinecraftServer server) {
		if (count(Stage.SMELT) == INGOTS) return;
		// Заранее обработанные материалы не дают запаса. Поштучная передача и пакетная
		// промывка работают и тогда, когда первый слиток готов раньше пятого кристалла.
		int limit = switch (stage) {
			case DISSOLVE -> 1;
			case WASH -> count(Stage.DISSOLVE) * 1000;
			case CRYSTAL -> count(Stage.WASH) / 200;
			case SHARD -> count(Stage.CRYSTAL);
			case CLUMP -> count(Stage.SHARD);
			case CRUSH -> count(Stage.CLUMP);
			case ENRICH -> count(Stage.CRUSH);
			case SMELT -> count(Stage.ENRICH);
		};
		int before = count(stage);
		if (before >= limit) return;
		int after = before + Math.min(operations, limit - before);
		counts.put(stage.recipe, after);
		setDirty();
		// Партия идёт по конвейеру. Отмечаем каждую стадию один раз, когда прошла вся партия.
		int required = switch (stage) {
			case DISSOLVE -> 1;
			case WASH -> 1000;
			default -> INGOTS;
		};
		if (after != required) return;
		if (stage == Stage.SMELT) award(server.getScoreboard());
		var name = Component.translatable("message.sbs_core.five." + stage.name().toLowerCase(java.util.Locale.ROOT));
		server.getPlayerList().broadcastSystemMessage(Component.translatable("message.sbs_core.five.stage",
				stage.ordinal() + 1, Stage.values().length, name), false);
	}

	private static void award(Scoreboard board) {
		var objective = board.getObjective(OBJECTIVE);
		if (objective == null) {
			objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal(OBJECTIVE),
					ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		var score = board.getOrCreatePlayerScore(FIVE, objective);
		if (score.get() != 1) score.set(1);
	}
}
