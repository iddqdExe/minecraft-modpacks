package io.github.iddqdexe.sbscore.eyes;

import com.mojang.authlib.GameProfile;
import io.github.iddqdexe.sbscore.SbsCore;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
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
	private static Player login(MinecraftServer server, GameProfile profile) {
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new Player(server, cookie);
		// В 26.3 данные загружает PrepareSpawnTask до placeNewPlayer. EmbeddedChannel минует этот этап.
		server.getPlayerList().loadPlayerData(new NameAndId(profile)).ifPresent(tag ->
				player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag)));
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	private static final class Player extends ServerPlayer {
		int messages;

		Player(MinecraftServer server, CommonListenerCookie cookie) {
			super(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
		}

		@Override
		public void sendSystemMessage(Component text, boolean overlay) {
			if (text.getString().startsWith("Команда открыла ")) messages++;
			super.sendSystemMessage(text, overlay);
		}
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
		SbsCore.LOGGER.info("Проверка tlr_eyes, интеграция {}, тестовые ID {}",
				enabled(), FabricLoader.getInstance().getModContainer("sbs_eyes_test").orElseThrow().getMetadata().getProvides());
		test.assertTrue(score(server, "enabled") == (enabled() ? 1 : 0), "Неверный #enabled");
		// GameTestServer повторно открывает world/data/minecraft/scoreboard.dat даже после падения.
		var saved = EYES.stream().filter(id -> score(server, id) == 1).toList();
		SbsCore.LOGGER.info("С прошлого запуска стенда сохранены Ока {}", saved);
		for (String id : saved) command(server, "scoreboard players reset #" + id + " tlr_eyes");
		var profile = new GameProfile(UUID.randomUUID(), "Builder");
		var first = login(server, profile);
		var second = login(server, new GameProfile(UUID.randomUUID(), "Scout"));
		if (FabricLoader.getInstance().isModLoaded("endrem")) {
			for (String id : EYES) {
				var item = BuiltInRegistries.ITEM.getOptional(Identifier.parse("endrem:" + id)).orElseThrow();
				first.getInventory().add(new ItemStack(item, 1));
				CriteriaTriggers.INVENTORY_CHANGED.trigger(first, first.getInventory(), new ItemStack(item, 1));
				test.assertTrue(score(server, id) <= 0, "Зачёт за добычу " + id);
			}
			first.getInventory().clearContent();
		}
		if (enabled()) {
			new TrialChecks(test, first, test.getLevel(), test.absolutePos(new BlockPos(1, 5, 1))).run();
			// Следующий сценарий отдельно проверяет каждую публичную функцию.
			for (String id : EYES) command(server, "scoreboard players reset #" + id + " tlr_eyes");
			first.getInventory().clearContent();
		} else {
			for (String id : EYES) {
				test.assertTrue(server.getAdvancements().get(Identifier.parse("sbs_core:eyes/" + id)) == null,
						"Испытание без интеграции " + id);
			}
		}
		command(server, "scoreboard players set #exotic_eye tlr_eyes 1");
		command(server, "scoreboard players set #guardian_eye tlr_eyes 0");
		for (String id : EYES) {
			first.messages = second.messages = 0;
			String name = "sbs_core:eyes/grant/" + id;
			test.assertTrue(server.getFunctions().get(Identifier.parse(name)).isPresent(), "Нет " + name);
			command(server, "function " + name);
			test.assertTrue(score(server, id) <= 0, "Выдача от консоли " + id);
			// Два исполнителя одной команды в одном тике и ещё один повтор.
			command(server, "execute as @a run function " + name);
			command(server, "execute as @a run function " + name);
			test.assertTrue(enabled() ? score(server, id) == 1 : score(server, id) <= 0, "Флаг " + id);
			test.assertTrue(first.messages == (enabled() ? 1 : 0) && first.messages == second.messages,
					"Число оповещений " + id + " у игроков " + first.messages + " и " + second.messages);
			if (FabricLoader.getInstance().isModLoaded("endrem")) {
				test.assertTrue(count(first, id) + count(second, id) == (enabled() ? 1 : 0), "Предмет " + id);
			}
		}
		server.getPlayerList().remove(first);
		var back = login(server, profile);
		test.assertTrue(back.getUUID().equals(first.getUUID()), "Другой игрок после входа");
		if (enabled()) {
			for (String id : EYES) {
				test.assertTrue(count(back, id) + count(second, id) == 1, "Инвентарь при входе " + id);
			}
		}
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
		SbsCore.LOGGER.info("Проверены {} функций, два игрока, перезаход и перезагрузка данных", EYES.size());
		test.succeed();
	}
}
