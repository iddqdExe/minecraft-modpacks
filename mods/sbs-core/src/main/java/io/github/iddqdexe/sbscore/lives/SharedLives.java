package io.github.iddqdexe.sbscore.lives;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Передаём событие обычному обработчику датапака. Только он меняет пул и решает, кто выбыл. */
public final class SharedLives {
	private static final Identifier ON_DEATH = Identifier.parse("sbs_lives:on_death");
	private static final String WAITING = "sbs_core.downed_body";
	private static final String COUNTED = "sbs_core.counted_body";

	private SharedLives() {
	}

	private static ScoreAccess deaths(ServerPlayer player) {
		var board = player.level().getScoreboard();
		var deaths = board.getObjective("sbs_lives.deaths");
		if (deaths == null || deaths.getCriteria() != ObjectiveCriteria.DEATH_COUNT
				|| player.level().getServer().getFunctions().get(ON_DEATH).isEmpty()) {
			return null;
		}
		return board.getOrCreatePlayerScore(player, deaths);
	}

	public static void leftDowned(ServerPlayer player) {
		if (deaths(player) != null) {
			player.addTag(WAITING);
		}
	}

	public static void timeout(ServerPlayer player, boolean hasBody) {
		var score = deaths(player);
		if (score == null) {
			return;
		}
		score.set(1);
		// Тег переживает выход и ванильный респаун. Без тела ждать решения игрока не нужно.
		if (hasBody) {
			player.addTag(COUNTED);
		}
	}

	public static void bodyResolved(ServerPlayer player, boolean rescued) {
		player.removeTag(COUNTED);
		if (player.removeTag(WAITING) && !rescued) {
			var score = deaths(player);
			if (score != null) score.set(1);
		}
	}

	public static void afterDeath(ServerPlayer player) {
		var tags = player.entityTags();
		if (!player.isSpectator() || (!tags.contains(COUNTED) && !tags.contains(WAITING))) {
			return;
		}
		// Убираем только что добавленную ванилью единицу. Событие таймаута может ещё ждать тика датапака.
		var score = deaths(player);
		if (score != null && score.get() > 0) {
			score.add(-1);
		}
	}
}
