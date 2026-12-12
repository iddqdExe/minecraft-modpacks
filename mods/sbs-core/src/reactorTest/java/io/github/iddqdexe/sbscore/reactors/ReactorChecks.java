package io.github.iddqdexe.sbscore.reactors;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

final class ReactorChecks {
	private static final ScoreHolder REACTOR = ScoreHolder.forNameOnly("#reactor");
	private static final ScoreHolder NEIGHBOR = ScoreHolder.forNameOnly("#control");

	// Мир этого стенда сохраняется. При повторном запуске JVM проверяем его до установки блоков.
	static boolean resume(GameTestHelper test) {
		if (Boolean.getBoolean("sbs.reactor.resume")) {
			marked(test, "После перезапуска сервера");
			test.succeed();
			return true;
		}
		var board = test.getLevel().getScoreboard();
		var objective = board.getObjective("tlr_tech");
		if (objective != null) board.resetSinglePlayerScore(REACTOR, objective);
		return false;
	}

	static void prepareExistingObjective(GameTestHelper test) {
		var board = test.getLevel().getScoreboard();
		var objective = board.getObjective("tlr_tech");
		if (objective == null) {
			objective = board.addObjective("tlr_tech", ObjectiveCriteria.DUMMY, Component.literal("Техника"),
					ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		board.getOrCreatePlayerScore(NEIGHBOR, objective).set(42);
	}

	static void unmarked(GameTestHelper test, String step) {
		var board = test.getLevel().getScoreboard();
		var objective = board.getObjective("tlr_tech");
		test.assertTrue(objective == null || board.getPlayerScoreInfo(REACTOR, objective) == null, step);
	}

	static void marked(GameTestHelper test, String step) {
		var board = test.getLevel().getScoreboard();
		var objective = board.getObjective("tlr_tech");
		test.assertTrue(objective != null && objective.getCriteria() == ObjectiveCriteria.DUMMY,
				step + " — нет dummy tlr_tech");
		var score = board.getPlayerScoreInfo(REACTOR, objective);
		test.assertTrue(score != null && score.value() == 1, step + " — нет единицы у #reactor");
	}

	static void saved(GameTestHelper test) {
		marked(test, "После остановки");
		test.getLevel().getServer().saveEverything(true, true, true);
	}

	static void checkNeighbor(GameTestHelper test) {
		var board = test.getLevel().getScoreboard();
		var score = board.getPlayerScoreInfo(NEIGHBOR, board.getObjective("tlr_tech"));
		test.assertTrue(score != null && score.value() == 42, "Изменён другой счёт");
	}
}
