package io.github.iddqdexe.sbscore.reactors;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public final class ReactorProgress {
	private static final String OBJECTIVE = "tlr_tech";
	private static final ScoreHolder REACTOR = ScoreHolder.forNameOnly("#reactor");

	private ReactorProgress() {
	}

	public static void mark(ServerLevel level) {
		var board = level.getScoreboard();
		var objective = board.getObjective(OBJECTIVE);
		if (objective == null) {
			objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal(OBJECTIVE),
					ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		if (objective.getCriteria() != ObjectiveCriteria.DUMMY) return;

		var score = board.getPlayerScoreInfo(REACTOR, objective);
		if (score == null || score.value() != 1) {
			board.getOrCreatePlayerScore(REACTOR, objective).set(1);
		}
	}
}
