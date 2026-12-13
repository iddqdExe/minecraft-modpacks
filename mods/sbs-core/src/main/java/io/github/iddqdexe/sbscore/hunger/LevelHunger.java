package io.github.iddqdexe.sbscore.hunger;

import net.minecraft.world.entity.player.Player;

/**
 * Шкала голода по уровню, как в MITE: 3 деления на старте, +1 за каждые 5 уровней, 10 на 35-м уровне.
 * Считаем по текущему уровню: потраченные на чары и наковальню уровни забирают деления.
 *
 * <p>Та же формула, что у сердец в датапаке sbs-core ({@code sbs_core:hearts/check}). Меняем — то и другое вместе.
 */
public final class LevelHunger {
	/** Единиц еды в ванильной шкале (10 делений по 2). */
	public static final int VANILLA_MAX = 20;
	private static final int START = 6;
	private static final int PER_STAGE = 2;
	private static final int LEVELS_PER_STAGE = 5;
	private static final int STAGES = 7;

	private LevelHunger() {
	}

	/** Предел шкалы в единицах еды: от 6 (3 деления) до 20 (10 делений). */
	public static int maxFood(Player player) {
		int stage = Math.min(Math.max(player.experienceLevel, 0) / LEVELS_PER_STAGE, STAGES);
		return START + PER_STAGE * stage;
	}

	/** В момент возрождения FoodData ещё не получала первый тик. */
	public static void respawn(Player player) {
		var food = player.getFoodData();
		int max = maxFood(player);
		((Holder) food).sbsCore$setMaxFood(max);
		food.setFoodLevel(Math.min(food.getFoodLevel(), max));
	}

	/** Предел шкалы, который хранит {@code FoodData}: его ставит игрок каждый тик. */
	public interface Holder {
		int sbsCore$getMaxFood();

		void sbsCore$setMaxFood(int maxFood);
	}
}
