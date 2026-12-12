package io.github.iddqdexe.sbscore.enderite;

import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.ScoreHolder;

public final class EnderiteGate {
	private static final boolean ACTIVE = FabricLoader.getInstance().isModLoaded("enderitemod")
			&& FabricLoader.getInstance().isModLoaded("mr_true_ending") && EyeRule.ACTIVE;
	private static final Identifier REMEMBER = Identifier.parse("sbs_core:era_8/remember");
	private static final Identifier ORE = Identifier.parse("enderitemod:cracked_enderite_ore");
	public static final ResourceKey<Recipe<?>> SCRAP = ResourceKey.create(Registries.RECIPE,
			Identifier.parse("enderitemod:enderite_scrap"));
	private static final ScoreHolder DRAGON = ScoreHolder.forNameOnly("#dragon");

	private EnderiteGate() {}

	// Без датапака сборки некому записать победу.
	public static boolean enabled(ServerLevel level) {
		return ACTIVE && EyeRule.enabled(level) && level.getServer().getFunctions().get(REMEMBER).isPresent();
	}

	// Не создаём ни табло, ни счёт.
	public static boolean locked(ItemStack stack, Level world) {
		if (!ACTIVE || !(world instanceof ServerLevel level) || !ORE.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))
				|| !enabled(level)) return false;
		return level.getServer().getScoreboard().getObjective("sbs_core.era") != null && !dragonDefeated(level);
	}

	public static boolean dragonDefeated(ServerLevel level) {
		var board = level.getServer().getScoreboard();
		var era = board.getObjective("sbs_core.era");
		if (era == null) return false;
		var dragon = board.getPlayerScoreInfo(DRAGON, era);
		return dragon != null && dragon.value() == 1;
	}

	// Отличаем горячий поток Create от промывки и остальных режимов без зависимости от jar.
	public interface Blasting {}
}
