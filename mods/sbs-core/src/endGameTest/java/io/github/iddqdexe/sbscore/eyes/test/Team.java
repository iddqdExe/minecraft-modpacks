package io.github.iddqdexe.sbscore.eyes.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.List;

/** Изолированный контракт tlr-trials. Каждый сценарий выполняется синхронно за один тик. */
final class Team implements AutoCloseable {
	private final Scoreboard board;
	private Objective objective;
	private final List<PlayerScoreEntry> initial;

	Team(GameTestHelper h) {
		board = h.getLevel().getServer().getScoreboard();
		objective = board.getObjective("tlr_eyes");
		h.assertTrue(objective != null, "Функция загрузки SBS Core не создала tlr_eyes");
		h.assertValueEqual(score("enabled"), EyesGameTests.ACTIVE ? 1 : 0, "Режим командных Ок");
		initial = List.copyOf(board.listPlayerScores(objective));
		clearRewards();
	}

	private void clearRewards() {
		for (var entry : List.copyOf(board.listPlayerScores(objective))) {
			if (!entry.owner().equals("#enabled")) {
				board.resetSinglePlayerScore(ScoreHolder.forNameOnly(entry.owner()), objective);
			}
		}
	}

	// Старый мир до первой загрузки функций SBS Core, затем режим с выключенными правилами.
	void beforeLoad(Runnable scenario) {
		board.removeObjective(objective);
		try {
			scenario.run();
		} finally {
			if (board.getObjective(objective.getName()) == null) {
				objective = board.addObjective(objective.getName(), objective.getCriteria(), objective.getDisplayName(),
						objective.getRenderType(), objective.displayAutoUpdate(), objective.numberFormat());
			} else {
				objective = board.getObjective(objective.getName());
			}
		}
	}

	static Team opened(GameTestHelper h) {
		var team = new Team(h);
		team.set("gravitite", 1);
		EyesGameTests.OTHERS.forEach(id -> team.set(id, 1));
		return team;
	}

	void set(String id, int value) {
		board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + id), objective).set(value);
	}

	int score(String id) {
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + id), objective);
		return score == null ? 0 : score.value();
	}

	@Override
	public void close() {
		clearRewards();
		for (var entry : initial) {
			board.getOrCreatePlayerScore(ScoreHolder.forNameOnly(entry.owner()), objective).set(entry.value());
		}
	}
}
