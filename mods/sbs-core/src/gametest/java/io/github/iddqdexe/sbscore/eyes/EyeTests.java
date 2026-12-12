package io.github.iddqdexe.sbscore.eyes;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.ScoreHolder;

public class EyeTests {
	private static final List<String> EYES = List.of("wither_eye", "guardian_eye", "magical_eye",
			"black_eye", "cold_eye", "corrupted_eye", "cryptic_eye", "cursed_eye", "evil_eye",
			"lost_eye", "nether_eye", "old_eye", "rogue_eye", "undead_eye", "witch_eye");

	private static boolean enabled() {
		return List.of("aether_ii", "mekanism", "endrem", "sbs_core").stream()
				.allMatch(FabricLoader.getInstance()::isModLoaded);
	}

	static int score(MinecraftServer server, String name) {
		var board = server.getScoreboard();
		var objective = board.getObjective("tlr_eyes");
		if (objective == null) throw new AssertionError("Нет tlr_eyes");
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + name), objective);
		return score == null ? -1 : score.value();
	}

	// Как GameTestHelper.makeMockServerPlayerInLevel, но с разными именами и повторным входом по UUID.
	private static ServerPlayer login(MinecraftServer server, GameProfile profile) {
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	static void command(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
	}

	static int count(ServerPlayer player, String id) {
		var item = BuiltInRegistries.ITEM.getOptional(Identifier.parse("endrem:" + id)).orElseThrow();
		return player.getInventory().countItem(item);
	}

	@GameTest(maxTicks = 600)
	public void world(GameTestHelper test) {
		var server = test.getLevel().getServer();
		test.assertTrue(score(server, "enabled") == (enabled() ? 1 : 0), "Неверный #enabled");
		var profile = new GameProfile(UUID.randomUUID(), "Builder");
		var first = login(server, profile);
		var second = login(server, new GameProfile(UUID.randomUUID(), "Scout"));
		command(server, "scoreboard players set #exotic_eye tlr_eyes 1");
		command(server, "scoreboard players set #guardian_eye tlr_eyes 0");
		for (String id : EYES) {
			String name = "sbs_core:eyes/grant/" + id;
			test.assertTrue(server.getFunctions().get(Identifier.parse(name)).isPresent(), "Нет " + name);
			command(server, "function " + name);
			test.assertTrue(score(server, id) <= 0, "Выдача от консоли " + id);
			// Два исполнителя одной команды в одном тике и ещё один повтор.
			command(server, "execute as @a run function " + name);
			command(server, "execute as @a run function " + name);
			test.assertTrue(enabled() ? score(server, id) == 1 : score(server, id) <= 0, "Флаг " + id);
			if (FabricLoader.getInstance().isModLoaded("endrem")) {
				test.assertTrue(count(first, id) + count(second, id) == (enabled() ? 1 : 0), "Предмет " + id);
			}
		}
		server.getPlayerList().remove(first);
		var back = login(server, profile);
		test.assertTrue(back.getUUID().equals(first.getUUID()), "Другой игрок после входа");
		command(server, "scoreboard players set #enabled tlr_eyes " + (enabled() ? 0 : 1));
		waitForReload(test, server.reloadResources(server.getPackRepository().getSelectedIds()), back, second);
	}

	private void waitForReload(GameTestHelper test, CompletableFuture<Void> reload, ServerPlayer back, ServerPlayer second) {
		if (!reload.isDone()) {
			test.runAfterDelay(1, () -> waitForReload(test, reload, back, second));
			return;
		}
		reload.join();
		test.runAfterDelay(2, () -> afterReload(test, back, second));
	}

	private void afterReload(GameTestHelper test, ServerPlayer back, ServerPlayer second) {
		var server = test.getLevel().getServer();
		test.assertTrue(score(server, "enabled") == (enabled() ? 1 : 0), "Зависший #enabled после reload");
		test.assertTrue(score(server, "exotic_eye") == 1, "Изменён флаг Slider");
		for (String id : EYES) {
			test.assertTrue(enabled() ? score(server, id) == 1 : score(server, id) <= 0, "Сброшено " + id);
			command(server, "execute as @a run function sbs_core:eyes/grant/" + id);
			if (FabricLoader.getInstance().isModLoaded("endrem")) {
				test.assertTrue(count(back, id) + count(second, id) == (enabled() ? 1 : 0), "После входа " + id);
			}
		}
		server.getPlayerList().remove(back);
		server.getPlayerList().remove(second);
		test.succeed();
	}
}
