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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.List;
import java.util.UUID;

public class BookTests {
	private static final String[] WINS = {"exotic_eye", "wither_eye", "guardian_eye", "magical_eye"};
	private static final String[] TRIALS = {"cold_eye", "lost_eye", "rogue_eye", "evil_eye", "corrupted_eye", "cryptic_eye",
			"black_eye", "witch_eye", "old_eye", "nether_eye", "undead_eye", "cursed_eye"};
	private static final Identifier PREVIOUS = Identifier.parse("sbs_core:era_7/gate");
	private static final boolean ACTIVE = Boolean.getBoolean("book8.active");
	private static final boolean INTEGRATED = Boolean.getBoolean("book8.integrated");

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
		if (!name.endsWith("_eye") && !name.equals("gravitite")) throw new IllegalArgumentException(name);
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

	private static void checkPack(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var quests = QuestManager.INSTANCE;
		var loader = FabricLoader.getInstance();
		for (String mod : List.of("aether_ii", "mekanism")) {
			// provides не достаточно: нужен контейнер самого порта.
			h.assertValueEqual(loader.getModContainer(mod).map(c -> c.getMetadata().getId().equals(mod)).orElse(false),
					ACTIVE, "Настоящий мод " + mod);
		}
		var keys = quests.getQuests().keySet();
		long seven = keys.stream().filter(key -> key.toString().startsWith("sbs_core:era_7/")).count();
		long eight = keys.stream().filter(key -> key.toString().startsWith("sbs_core:era_8/")).count();
		h.assertValueEqual(seven, ACTIVE ? 17L : 0L, "Число заданий эпохи 7");
		h.assertValueEqual(eight, ACTIVE ? 20L : 0L, "Число заданий эпохи 8");
		h.assertValueEqual(quests.get(id("gravitite")) != null, ACTIVE, "Пластина гравитита");
		h.assertValueEqual(quests.get(PREVIOUS) != null, ACTIVE, "Врата 7");
		h.assertValueEqual(quests.get(id("gate")) != null, ACTIVE, "Врата 8");
		var board = server.getScoreboard();
		var eyes = board.getObjective("tlr_eyes");
		if (!INTEGRATED) {
			h.assertTrue(eyes == null, "Одна книга не создаёт табло Ок");
			return;
		}
		for (String function : List.of("eyes/load", "era_7/sync", "era_8/watch", "era_8/sync", "era/open_9")) {
			h.assertTrue(server.getFunctions().get(Identifier.parse("sbs_core:" + function)).isPresent(), function);
		}
		for (String name : List.of("five", "reactor")) {
			var key = Identifier.parse("sbs_core:era_7/" + name);
			h.assertTrue(server.getAdvancements().get(key) != null, "Нет достижения " + key);
		}
		h.assertTrue(eyes != null && eyes.getCriteria() == ObjectiveCriteria.DUMMY, "SBS Core создаёт tlr_eyes");
		var enabled = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#enabled"), eyes);
		h.assertTrue(enabled != null, "SBS Core не записал #enabled");
		h.assertValueEqual(enabled.value(), ACTIVE ? 1 : 0, "Интеграция Ок");
		h.assertValueEqual(server.getAdvancements().get(Identifier.parse("sbs_core:eyes/cold_eye")) != null,
				ACTIVE, "Испытания SBS Core");
		System.out.printf("Книга: глава 7 — %d, глава 8 — %d, #enabled = %d%n", seven, eight, enabled.value());
	}

	private static void noEyes(GameTestHelper h, ServerPlayer player) {
		for (var group : List.of(WINS, TRIALS)) {
			for (String eye : group) {
				BuiltInRegistries.ITEM.getOptional(Identifier.parse("endrem:" + eye)).ifPresent(item ->
						h.assertValueEqual(player.getInventory().countItem(item), 0, "Книга выдала " + eye));
				if (!ACTIVE) h.assertFalse(earned(player, id(eye)), "Ложный зачёт " + eye);
			}
		}
	}

	private static void reload(GameTestHelper h, Runnable next) {
		var server = h.getLevel().getServer();
		server.reloadResources(server.getPackRepository().getSelectedIds()).join();
		// После смены ресурсов тег minecraft:load выполняется на следующем тике.
		h.runAfterDelay(2, () -> {
			checkPack(h);
			next.run();
		});
	}

	@GameTest(maxTicks = 600)
	public void chapter(GameTestHelper h) {
		var server = h.getLevel().getServer();
		checkPack(h);
		var explorer = new GameProfile(UUID.randomUUID(), "Explorer");
		var first = join(h, explorer);
		sync(h);
		h.assertFalse(earned(first, id("eyes")), "До испытаний нет зачёта");
		h.assertFalse(earned(first, id("gravitite")), "До изготовления нет зачёта");
		noEyes(h, first);
		if (INTEGRATED) {
			// Имитируем только уже пройденные испытания. Без портов они должны остаться неактивны.
			for (String name : WINS) flag(h, name, 1);
			for (int i = 4; i < TRIALS.length; i++) flag(h, TRIALS[i], 1);
		}
		if (!ACTIVE) {
			if (INTEGRATED) flag(h, "gravitite", 1);
			sync(h);
			noEyes(h, first);
			reload(h, () -> {
				sync(h);
				noEyes(h, first);
				h.assertFalse(earned(first, id("gravitite")), "Без портов пластина не засчитывается");
				h.assertFalse(earned(first, id("eyes")) || earned(first, id("dragon")), "Ложный зачёт без портов");
				h.assertValueEqual(result(h, "world"), 0, "Эпоха не открыта");
				h.succeed();
			});
			return;
		}

		var gate = id("gate");
		var quest = QuestManager.INSTANCE.get(gate);
		var traveller = new GameProfile(UUID.randomUUID(), "Traveller");
		var absent = join(h, traveller);
		server.getPlayerList().remove(absent);
		flag(h, "exotic_eye", 0);
		flag(h, "gravitite", 1);
		sync(h);
		h.assertTrue(earned(first, id("gravitite")), "Пластина до победы над Slider");
		h.assertFalse(earned(first, id("exotic_eye")) || earned(first, id("eyes")), "Пластина не заменяет победу");
		flag(h, "exotic_eye", 1);
		h.assertFalse(TeamQuests.accept(first, gate, quest).ok(), "Нужны врата 7");
		h.assertTrue(quest.shown(0, "ru_ru").getString().contains("Ока"), "Русская цель вместо служебного имени");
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
		noEyes(h, first);
		h.assertTrue(server.getAdvancements().get(Identifier.parse("true_ending:kill_dragon")) != null, "Загружен True Ending");

		// Решающий удар по сидящему дракону проходит через код урона Minecraft.
		var dragon = h.spawn(EntityTypes.ENDER_DRAGON, 2, 2, 2);
		dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
		dragon.hurt(h.getLevel(), dragon.head, first.damageSources().playerAttack(first), 1000);
		h.assertTrue(earned(first, Identifier.parse("minecraft:end/kill_dragon")), "Настоящий триггер убийства дракона");
		h.assertValueEqual(result(h, "dragon"), 1, "Мир запоминает победу до следующей сверки");
		server.getPlayerList().remove(first);
		reload(h, () -> checkGate(h, traveller, explorer));
	}

	private static void checkGate(GameTestHelper h, GameProfile traveller, GameProfile explorer) {
		var gate = id("gate");
		var quest = QuestManager.INSTANCE.get(gate);
		// Победитель вышел до первой сверки, его напарник пропустил бой целиком.
		var late = join(h, traveller);
		h.assertFalse(earned(late, Identifier.parse("minecraft:end/kill_dragon")), "У напарника нет личной победы");
		sync(h);
		h.assertTrue(earned(late, id("dragon")), "Зачёт без победителя в игре");
		var first = join(h, explorer);
		sync(h);
		for (var player : new ServerPlayer[]{first, late}) {
			h.assertTrue(earned(player, id("dragon")), "Зачёт после перезагрузки и позднего входа");
			// В этом стенде предыдущая глава пройдена до принятия заданий.
			state(player).complete(PREVIOUS);
			state(player).accept(id("exotic_eye"));
			state(player).accept(id("gravitite"));
			FabricQuestHooks.onPlayerTickReach(player);
			h.assertTrue(state(player).isCompleted(id("exotic_eye")), "Личный квест задним числом");
			h.assertTrue(earned(player, id("gravitite")) && state(player).isCompleted(id("gravitite")),
					"Общая пластина при позднем входе и принятии задания");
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
			noEyes(h, player);
		}
		run(h, "scoreboard players set #world sbs_core.era 10");
		run(h, "function sbs_core:era/open_9");
		h.assertValueEqual(result(h, "world"), 10, "Поздняя награда не откатывает прогресс");
		h.succeed();
	}
}
