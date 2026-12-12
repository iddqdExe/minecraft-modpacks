package io.github.iddqdexe.sbscore.portal.test;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

// Только стенд GameTest. Результаты работы других модулей подставляем в общее табло мира.
final class TechScores {
	private final Scoreboard board;

	TechScores(ServerPlayer player) {
		board = player.level().getScoreboard();
	}

	Objective objective() {
		return board.getObjective("tlr_tech");
	}

	void clear() {
		var old = objective();
		if (old != null) board.removeObjective(old);
	}

	void prepare(Integer five, Integer reactor) {
		clear();
		board.addObjective("tlr_tech", ObjectiveCriteria.DUMMY, Component.literal("tlr_tech"),
				ObjectiveCriteria.RenderType.INTEGER, false, null);
		if (five != null) set("#five", five);
		if (reactor != null) set("#reactor", reactor);
	}

	void set(String name, int value) {
		board.getOrCreatePlayerScore(ScoreHolder.forNameOnly(name), objective()).set(value);
	}

	Integer read(String name) {
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), objective());
		return score == null ? null : score.value();
	}
}
