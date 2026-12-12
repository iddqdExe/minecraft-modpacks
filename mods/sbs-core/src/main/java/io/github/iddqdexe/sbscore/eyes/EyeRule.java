package io.github.iddqdexe.sbscore.eyes;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.scores.ScoreHolder;

import java.util.List;

/** Общий прогресс The Long Road. Здесь пишем только свой флаг изготовления пластины. */
public final class EyeRule {
	public static final boolean ACTIVE = FabricLoader.getInstance().isModLoaded("endrem")
			&& FabricLoader.getInstance().isModLoaded("aether_ii")
			&& FabricLoader.getInstance().isModLoaded("mekanism");
	public static final Identifier REQUIRED = Identifier.parse("endrem:exotic_eye");
	static final String OBJECTIVE = "tlr_eyes";
	private static final Identifier PLATE = Identifier.parse("aether_ii:gravitite_plate");
	private static final String GRAVITITE = "gravitite";
	static final List<Identifier> MANDATORY = List.of(REQUIRED, eye("wither_eye"), eye("guardian_eye"), eye("magical_eye"));
	static final List<Identifier> OPTIONAL = List.of(eye("black_eye"), eye("cold_eye"), eye("corrupted_eye"),
			eye("cryptic_eye"), eye("cursed_eye"), eye("evil_eye"), eye("lost_eye"), eye("nether_eye"),
			eye("old_eye"), eye("rogue_eye"), eye("undead_eye"), eye("witch_eye"));

	private EyeRule() {}

	private static Identifier eye(String path) {
		return Identifier.fromNamespaceAndPath("endrem", path);
	}

	public static boolean enabled(LevelReader world) {
		return ACTIVE && world instanceof ServerLevel level && flag(level, "enabled");
	}

	private static boolean flag(ServerLevel level, String name) {
		var board = level.getServer().getScoreboard();
		var objective = board.getObjective(OBJECTIVE);
		if (objective == null) return false;
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + name), objective);
		return score != null && score.value() == 1;
	}

	public static void altarResult(ServerLevel level, ItemStack result) {
		if (!ACTIVE || !PLATE.equals(BuiltInRegistries.ITEM.getKey(result.getItem()))
				|| !enabled(level) || flag(level, GRAVITITE)) return;
		var server = level.getServer();
		var board = server.getScoreboard();
		board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + GRAVITITE), board.getObjective(OBJECTIVE)).set(1);
		server.getPlayerList().broadcastSystemMessage(Component.translatable("hint.sbs_core.slider_ready"), false);
	}

	public static boolean canWake(ServerLevel level, Entity attacker) {
		if (!enabled(level) || flag(level, GRAVITITE)) return true;
		if (attacker instanceof ServerPlayer player) {
			player.sendOverlayMessage(Component.translatable("hint.sbs_core.slider_altar"));
		}
		return false;
	}

	public static boolean isEye(Identifier id) {
		return MANDATORY.contains(id) || OPTIONAL.contains(id);
	}

	static boolean unlocked(ServerLevel level, Identifier id) {
		return isEye(id) && flag(level, id.getPath());
	}

	static Component name(Identifier id) {
		return BuiltInRegistries.ITEM.get(id).orElseThrow().value().getDefaultInstance().getHoverName();
	}
}
