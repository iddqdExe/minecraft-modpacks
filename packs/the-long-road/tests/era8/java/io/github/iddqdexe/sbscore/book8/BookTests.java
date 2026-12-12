package io.github.iddqdexe.sbscore.book8;

import com.erikedits.justquests.data.PlayerQuestData;
import com.erikedits.justquests.data.QuestManager;
import com.erikedits.justquests.event.FabricQuestHooks;
import com.erikedits.justquests.progress.QuestProgressService;
import com.erikedits.justquests.storage.WorldQuestStore;
import com.erikedits.justquests.team.TeamQuests;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.scores.ScoreHolder;

import java.util.UUID;

public class BookTests {
	private static final String[] WINS = {"exotic_eye", "wither_eye", "guardian_eye", "magical_eye"};
	private static final String[] TRIALS = {"cold_eye", "lost_eye", "rogue_eye", "evil_eye", "corrupted_eye", "cryptic_eye",
			"black_eye", "witch_eye", "old_eye", "nether_eye", "undead_eye", "cursed_eye"};
	private static final Identifier PREVIOUS = Identifier.parse("sbs_core:era_7/gate");

	private static Identifier id(String path) {
		return Identifier.parse("sbs_core:era_8/" + path);
	}

	private static PlayerQuestData state(ServerPlayer player) {
		return WorldQuestStore.get().get(player.getUUID());
	}

	// Аналог makeMockServerPlayerInLevel с разными именами для команды JustQuests.
	private static ServerPlayer join(GameTestHelper h, GameProfile profile) {
		var server = h.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, h.getLevel(), profile, cookie.clientInformation());
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		run(h, "team join sbs_road " + profile.name());
		return player;
	}

	private static void run(GameTestHelper h, String command) {
		var server = h.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static boolean earned(ServerPlayer player, Identifier key) {
		var holder = player.level().getServer().getAdvancements().get(key);
		return player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	private static void flag(GameTestHelper h, String name, int value) {
		run(h, "scoreboard players set #" + name + " tlr_eyes " + value);
	}

	private static int result(GameTestHelper h, String name) {
		var board = h.getLevel().getScoreboard();
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + name), board.getObjective("sbs_core.era"));
		return score == null ? 0 : score.value();
	}

	private static void sync(GameTestHelper h) {
		run(h, "function sbs_core:era_8/watch");
	}

	@GameTest
	public void chapter(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var quests = QuestManager.INSTANCE;
		var active = Boolean.getBoolean("book8.active");
		long count = quests.getQuests().keySet().stream().filter(key -> key.getPath().startsWith("era_8/")).count();
		h.assertValueEqual(count, active ? 19L : 0L, "Главу видно только в новом составе");
		var explorer = new GameProfile(UUID.randomUUID(), "Explorer");
		var first = join(h, explorer);
		sync(h);
		h.assertTrue(h.getLevel().getScoreboard().getObjective("tlr_eyes") == null, "Книга не создаёт табло Ок");
		h.assertFalse(earned(first, id("eyes")), "Без интеграции нет зачёта");
		if (!active) {
			h.succeed();
			return;
		}

		var gate = id("gate");
		var quest = quests.get(gate);
		var traveller = new GameProfile(UUID.randomUUID(), "Traveller");
		var absent = join(h, traveller);
		server.getPlayerList().remove(absent);
		h.assertFalse(TeamQuests.accept(first, gate, quest).ok(), "Нужны врата 7");
		h.assertTrue(quest.shown(0, "ru_ru").getString().contains("Ока"), "Русская цель вместо служебного имени");
		run(h, "scoreboard objectives add tlr_eyes dummy");
		for (String name : WINS) flag(h, name, 1);
		for (int i = 4; i < TRIALS.length; i++) flag(h, TRIALS[i], 1);
		for (int off : new int[]{0, 2}) {
			flag(h, "enabled", off);
			sync(h);
			h.assertFalse(earned(first, id("exotic_eye")), "Отключённые испытания");
		}

		flag(h, "enabled", 1);
		for (String name : WINS) {
			flag(h, name, 0);
			sync(h);
			h.assertFalse(earned(first, id("eyes")), "Нужно Око " + name);
			flag(h, name, 1);
		}
		flag(h, TRIALS[4], 2);
		sync(h);
		h.assertFalse(earned(first, id("eyes")), "Семь разных Ок и дубль");
		flag(h, TRIALS[4], 1);
		sync(h);
		h.assertTrue(earned(first, id("eyes")), "Четыре и последние восемь из двенадцати");
		h.assertFalse(earned(first, id("dragon")), "Впереди ещё бой");
		h.assertTrue(server.getAdvancements().get(Identifier.parse("true_ending:kill_dragon")) != null, "Загружен True Ending");

		// Решающий удар по сидящему дракону проходит через код урона Minecraft.
		var dragon = h.spawn(EntityTypes.ENDER_DRAGON, 2, 2, 2);
		dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
		dragon.hurt(h.getLevel(), dragon.head, first.damageSources().playerAttack(first), 1000);
		h.assertTrue(earned(first, Identifier.parse("minecraft:end/kill_dragon")), "Настоящий триггер убийства дракона");
		h.assertValueEqual(result(h, "dragon"), 1, "Мир запоминает победу до следующей сверки");
		server.getPlayerList().remove(first);
		server.reloadResources(server.getPackRepository().getSelectedIds()).join();
		// Победитель вышел до первой сверки, его напарник пропустил бой целиком.
		var late = join(h, traveller);
		h.assertFalse(earned(late, Identifier.parse("minecraft:end/kill_dragon")), "У напарника нет личной победы");
		sync(h);
		h.assertTrue(earned(late, id("dragon")), "Зачёт без победителя в игре");
		first = join(h, explorer);
		sync(h);
		for (var player : new ServerPlayer[]{first, late}) {
			h.assertTrue(earned(player, id("dragon")), "Зачёт после перезагрузки и позднего входа");
			// В этом стенде предыдущая глава пройдена до принятия заданий.
			state(player).complete(PREVIOUS);
			state(player).accept(id("exotic_eye"));
			FabricQuestHooks.onPlayerTickReach(player);
			h.assertTrue(state(player).isCompleted(id("exotic_eye")), "Личный квест задним числом");
		}
		var accepted = TeamQuests.accept(late, gate, quest);
		h.assertTrue(accepted.ok(), accepted.toString());
		FabricQuestHooks.onPlayerTickReach(late);
		h.assertValueEqual(result(h, "world"), 0, "До получения награды эпоха ещё не открылась");
		for (var player : new ServerPlayer[]{first, late}) {
			var progress = state(player);
			h.assertTrue(progress.isCompleted(gate), "Командные врата задним числом");
			h.assertTrue(QuestProgressService.claim(player, progress, gate), "Награда каждому участнику");
			h.assertValueEqual(result(h, "world"), 9, "Награда открыла эпоху 9");
			sync(h);
			h.assertFalse(QuestProgressService.claim(player, progress, gate), "Награда одноразовая");
		}
		run(h, "scoreboard players set #world sbs_core.era 10");
		run(h, "function sbs_core:era/open_9");
		h.assertValueEqual(result(h, "world"), 10, "Поздняя награда не откатывает прогресс");
		h.succeed();
	}
}
