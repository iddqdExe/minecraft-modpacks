package io.github.iddqdexe.sbscore.eyes.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Изолированный контракт tlr-trials. Каждый сценарий выполняется синхронно за один тик. */
final class Team implements AutoCloseable {
	private final Scoreboard board;
	private final Objective objective;

	Team(GameTestHelper h) {
		board = h.getLevel().getServer().getScoreboard();
		objective = board.addObjective("tlr_eyes", ObjectiveCriteria.DUMMY, Component.literal("tlr_eyes"),
				ObjectiveCriteria.RenderType.INTEGER, false, null);
		set("enabled", 1);
	}

	static Team opened(GameTestHelper h) {
		var team = new Team(h);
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
		board.removeObjective(objective);
	}
}
