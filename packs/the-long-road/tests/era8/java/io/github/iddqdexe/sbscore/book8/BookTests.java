package io.github.iddqdexe.sbscore.book8;

import com.mojang.authlib.GameProfile;
import dev.nightbeam.corerpg.quests.network.Payloads;
import dev.nightbeam.corerpg.quests.server.ServerPacketHandler;
import dev.nightbeam.corerpg.quests.server.ServerQuests;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.ScoreHolder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public class BookTests {
	private static ServerPlayer join(GameTestHelper h, String name) {
		var server = h.getLevel().getServer();
		var profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, h.getLevel(), profile, cookie.clientInformation());
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.setPermanentlyInvulnerable(true);
		return player;
	}

	private static void run(GameTestHelper h, String command) {
		var s = h.getLevel().getServer();
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
	}

	private static boolean done(ServerPlayer p, String id) {
		var q = ServerQuests.get();
		return q.logicOf(p).isCompleted(q.book().quest(id));
	}

	private static void give(ServerPlayer p, String item, int count) {
		p.addItem(new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse(item)).orElseThrow().value(), count));
		ServerQuests.get().engine().recheckAll(p);
	}

	private static int era(GameTestHelper h) {
		var board = h.getLevel().getScoreboard();
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#world"), board.getObjective("sbs_core.era"));
		return score == null ? 0 : score.value();
	}

	private static void first(GameTestHelper h, ServerPlayer a, ServerPlayer b) {
		var q = ServerQuests.get();
		run(h, "function sbs_core:tick");
		h.assertTrue(a.getTeam() != null && a.getTeam() == b.getTeam() && a.getTeam().getName().equals("sbs_road"), "Ванильная команда");
		h.assertFalse(q.teamOf(a).id().equals(q.teamOf(b).id()), "Раздельные партии");
		h.assertFalse(q.canEdit(a), "Редактор закрыт");
		ServerPacketHandler.teamAction(new Payloads.TeamAction("create", "Road"), a);
		ServerPacketHandler.teamAction(new Payloads.TeamAction("invite", b.getScoreboardName()), a);
		ServerPacketHandler.teamAction(new Payloads.TeamAction("accept", q.teamOf(a).id().toString()), b);
		h.assertTrue(q.teamOf(a).id().equals(q.teamOf(b).id()), "Партия до первого задания");
		h.assertFalse(q.logicOf(a).canStart(q.book().quest("e1/fire")), "Следующая глава закрыта");
		q.engine().submit(a, "e0/welcome/t1");
		give(a, "stick", 2);
		give(b, "stick", 2);
		h.assertFalse(done(a, "e0/sticks"), "Стопки не складываются между игроками");
		give(b, "stick", 2);
		give(a, "smithing_progression:fiber", 3);
		give(b, "string", 2);
		give(b, "flint", 2);
		give(a, "smithing_progression:flint_shovel", 1);
		h.assertTrue(done(b, "e0/shovel"), "Общая лопата");
		a.getInventory().setSelectedSlot(a.getInventory().findSlotMatchingItem(new ItemStack(
				BuiltInRegistries.ITEM.getValue(Identifier.parse("smithing_progression:flint_shovel")))));
		var pos = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
		a.level().setBlockAndUpdate(pos, Blocks.GRAVEL.defaultBlockState());
		h.assertTrue(a.gameMode.destroyBlock(pos), "Гравий лопатой");
		give(b, "flint", 4);
		h.assertTrue(done(a, "e0/gravel"), "Расколотый блок и кремень");
		give(a, "smithing_progression:flint_pickaxe", 1);
		give(b, "smithing_progression:flint_axe", 1);
		give(b, "crafting_table", 1);
		give(a, "cobblestone", 8);
		h.assertFalse(done(a, "e0/gate"), "Нет угля");
		give(a, "coal", 1);
		for (var p : List.of(a, b)) q.engine().recheckAll(p);
		for (var p : List.of(a, b)) {
			h.assertTrue(done(p, "e0/gate"), "Первые врата");
			h.assertTrue(q.logicOf(p).canStart(q.book().quest("e1/fire")), "Доступно задание 1");
			h.assertValueEqual(p.totalExperience, 55, "Опыт каждому");
			h.assertValueEqual(p.getInventory().countItem(Items.BREAD), 7, "Еда каждому");
			h.assertFalse(q.engine().claim(p, "e0/gate/xp", 0), "Повторная выдача опыта");
		}
		h.assertValueEqual(a.getInventory().countItem(Items.STRING) + b.getInventory().countItem(Items.STRING), 5, "Три нити один раз");
		h.assertValueEqual(era(h), 1, "Команда первых врат");
		System.out.println("Книга · первая глава и награды проверены");
	}

	private static void sync(GameTestHelper h, ServerPlayer p) {
		run(h, "function sbs_core:era_8/watch");
		ServerQuests.get().engine().recheckAll(p);
	}

	private static void late(GameTestHelper h, ServerPlayer a, ServerPlayer b) {
		var q = ServerQuests.get();
		var players = h.getLevel().getServer().getPlayerList();
		players.remove(b);
		// Подготовка только предыдущих врат и машин. Зачёт технологических условий идёт через функции.
		q.engine().forceComplete(q.teamOf(a), q.book().quest("e6/gate"), a);
		for (var name : List.of("infuser", "circuits", "triple", "quad", "atomic", "acid", "crystals", "core"))
			q.engine().forceComplete(q.teamOf(a), q.book().quest("e7/" + name), a);
		if (h.getLevel().getScoreboard().getObjective("tlr_tech") == null)
			run(h, "scoreboard objectives add tlr_tech dummy");
		run(h, "scoreboard players set #five tlr_tech 1");
		run(h, "function sbs_core:era_7/sync");
		q.engine().recheckAll(a);
		h.assertTrue(done(a, "e7/five") && !done(a, "e7/gate"), "Одной линии мало");
		run(h, "scoreboard players set #reactor tlr_tech 1");
		run(h, "function sbs_core:era_7/sync");
		q.engine().recheckAll(a);
		h.assertTrue(done(a, "e7/gate") && !done(a, "e7/echo"), "Эхо не блокирует врата");
		run(h, "advancement grant RoadOne only aether_ii:enter_holy_isles");
		for (var f : List.of("gravitite", "exotic_eye", "wither_eye", "guardian_eye", "cold_eye", "lost_eye",
				"rogue_eye", "evil_eye", "corrupted_eye", "cryptic_eye", "witch_eye", "nether_eye"))
			run(h, "scoreboard players set #" + f + " tlr_eyes 1");
		sync(h, a);
		h.assertFalse(done(a, "e8/eyes"), "3 + 8");
		run(h, "scoreboard players set #nether_eye tlr_eyes 0");
		run(h, "scoreboard players set #magical_eye tlr_eyes 1");
		sync(h, a);
		h.assertFalse(done(a, "e8/eyes"), "4 + 7");
		run(h, "scoreboard players set #nether_eye tlr_eyes 1");
		sync(h, a);
		h.assertTrue(done(a, "e8/eyes") && !done(a, "e8/gate"), "4 + 8 до дракона");
		for (var key : List.of("field", "industry", "adventure"))
			h.assertFalse(done(a, "e8/" + key), "Зачёт 3 + 3 + 2 без полных групп");
		var late = join(h, "RoadTwo");
		run(h, "function sbs_core:era_7/sync");
		sync(h, late);
		h.assertTrue(done(late, "e8/eyes"), "Опоздавший видит общие цели");
		for (var id : List.of("era_7/five", "era_7/reactor", "era_8/eyes")) {
			var adv = late.level().getServer().getAdvancements().get(Identifier.parse("sbs_core:" + id));
			h.assertTrue(late.getAdvancements().getOrStartProgress(adv).isDone(), id);
		}
		h.assertTrue(q.logicOf(late).isClaimed(q.book().reward("e8/eyes/xp"), late.getUUID()), "Личная награда опоздавшему");
		h.assertValueEqual(late.getInventory().countItem(Items.COMPASS), 0, "Общий компас не продублирован");
		run(h, "scoreboard players set #old_eye tlr_eyes 1");
		run(h, "execute as RoadOne run function sbs_core:era_8/remember");
		sync(h, late);
		h.assertTrue(done(a, "e8/field") && done(a, "e8/gate"), "Группа и дракон");
		h.assertValueEqual(era(h), 9, "Открыта эпоха 9");
		run(h, "function sbs_core:era/open_1");
		h.assertValueEqual(era(h), 9, "Эпоха не понижается");
		for (var p : List.of(a, late)) {
			for (var item : BuiltInRegistries.ITEM.keySet()) {
				if (item.getNamespace().equals("endrem") && item.getPath().endsWith("_eye"))
					h.assertValueEqual(p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(item)), 0, "Нет выдачи Ока");
			}
			players.remove(p);
		}
		q.save();
		System.out.println("Книга · опоздавший игрок, Ока и врата проверены");
	}

	// Новый игрок, у которого ещё не было ни партии, ни личных отметок в этом мире.
	private static void newcomer(GameTestHelper h, ServerPlayer leader) {
		var q = ServerQuests.get();
		var players = h.getLevel().getServer().getPlayerList();
		var guest = join(h, "Guest");
		h.assertFalse(done(guest, "e0/gate"), "Эпоха мира не завершает книгу чужой партии");
		ServerPacketHandler.teamAction(new Payloads.TeamAction("invite", "Guest"), leader);
		ServerPacketHandler.teamAction(new Payloads.TeamAction("accept", q.teamOf(leader).id().toString()), guest);
		h.assertTrue(done(guest, "e8/gate"), "Новому участнику доступен прогресс партии");
		players.remove(guest);
		var back = join(h, "Guest");
		run(h, "function sbs_core:era_7/sync");
		sync(h, back);
		h.assertTrue(q.logicOf(back).isClaimed(q.book().reward("e0/gate/xp"), back.getUUID()), "Автовыдача при входе");
		h.assertTrue(back.totalExperience >= 55, "Есть опыт за предыдущие главы");
		h.assertValueEqual(back.getInventory().countItem(Items.COMPASS), 0, "Компас остался у партии");
		players.remove(back);
	}

	@GameTest(maxTicks = 600)
	public void chapter(GameTestHelper h) {
		var q = ServerQuests.get();
		h.assertValueEqual(q.book().chapters.size(), 10, "Десять глав");
		h.assertValueEqual(q.book().allQuests().size(), 162, "Все задания");
		if (!Boolean.parseBoolean(System.getProperty("book8.active", "true"))) {
			h.assertTrue(h.getLevel().getServer().getAdvancements().get(Identifier.parse("sbs_core:eyes/cold_eye")) == null,
					"Условие интеграции Ок");
			h.succeed();
			return;
		}
		var a = join(h, "RoadOne");
		var b = join(h, "RoadTwo");
		if (Boolean.getBoolean("book8.restart")) {
			h.assertTrue(q.teamOf(a).id().equals(q.teamOf(b).id()), "Партия после рестарта");
			for (var p : List.of(a, b)) {
				h.assertTrue(done(p, "e0/gate") && done(p, "e8/gate"), "Врата сохранены");
				h.assertFalse(q.engine().claim(p, "e0/gate/xp", 0), "Повторная выдача после рестарта");
				h.assertTrue(q.logicOf(p).canStart(q.book().quest("e9/islands")), "Доступ к финалу");
			}
			newcomer(h, a);
			for (var p : List.of(a, b)) h.getLevel().getServer().getPlayerList().remove(p);
			System.out.println("Книга · перезапуск и новый участник проверены");
		} else {
			first(h, a, b);
			q.reloadBook();
			h.assertTrue(done(b, "e0/gate"), "Перезагрузка книги");
			late(h, a, b);
		}
		h.succeed();
	}
}
