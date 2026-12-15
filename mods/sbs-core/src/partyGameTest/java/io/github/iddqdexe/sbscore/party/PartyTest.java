package io.github.iddqdexe.sbscore.party;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.nightbeam.corerpg.quests.network.Payloads;
import dev.nightbeam.corerpg.quests.server.ServerQuests;
import dev.nightbeam.corerpg.quests.team.Team;
import dev.nightbeam.corerpg.quests.util.JsonUtil;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PartyTest {
	private static final Map<UUID, JsonObject> STATES = new HashMap<>();

	public static void capture(ServerPlayer player, Payloads.SyncState state) {
		STATES.put(player.getUUID(), JsonUtil.parse(JsonUtil.gunzip(state.data())).getAsJsonObject());
	}

	private static CommandSourceStack login(MinecraftServer server, String name) {
		var profile = new GameProfile(UUID.randomUUID(), name);
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.ALL);
	}

	private static int run(CommandSourceStack source, String command) {
		try {
			return source.getServer().getCommands().getDispatcher().execute("team " + command, source);
		} catch (CommandSyntaxException e) {
			throw new AssertionError(command, e);
		}
	}

	private static boolean suggested(CommandSourceStack source, Team party) {
		var dispatcher = source.getServer().getCommands().getDispatcher();
		var parsed = dispatcher.parse("team party join ", source);
		return dispatcher.getCompletionSuggestions(parsed).join().getList().stream()
				.anyMatch(suggestion -> suggestion.getText().equals(party.shortId()));
	}

	@GameTest
	public void permissions(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var player = login(server, "RoadPlayer");
		var operator = player.withPermission(LevelBasedPermissionSet.GAMEMASTER);
		var team = server.getCommands().getDispatcher().getRoot().getChild("team");
		h.assertValueEqual(LevelBasedPermissionSet.ALL.level().id(), 0, "Уровень игрока");
		h.assertValueEqual(LevelBasedPermissionSet.GAMEMASTER.level().id(), 2, "Уровень функции");
		h.assertTrue(team.canUse(player), "Недоступен корень /team");
		for (String name : List.of("add", "remove", "empty", "join", "leave", "modify", "list", "server")) {
			var branch = team.getChild(name);
			h.assertFalse(branch.canUse(player), name);
			h.assertFalse(branch.canUse(player.withPermission(LevelBasedPermissionSet.MODERATOR)), name);
			h.assertTrue(branch.canUse(operator), name);
		}
		for (String name : List.of("info", "create", "invite", "accept", "decline", "kick", "promote", "demote",
				"transfer", "ally", "disband", "chat", "msg", "settings", "party")) {
			h.assertTrue(team.getChild(name).canUse(player), name);
		}
		run(operator, "add sbs_road");
		run(operator, "join sbs_road @a[team=]");
		h.assertTrue(server.getScoreboard().getPlayersTeam("RoadPlayer") != null, "Не сработал tick");
		run(operator, "leave RoadPlayer");
		run(operator, "join sbs_road");
		h.assertValueEqual(server.getScoreboard().getPlayersTeam("RoadPlayer").getName(), "sbs_road", "Ванильный join");
		run(operator, "remove sbs_road");
		h.succeed();
	}

	@GameTest
	public void party(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var host = login(server, "RoadHost");
		var guest = login(server, "RoadGuest");
		var viewer = login(server, "Observer");
		var quests = ServerQuests.get();
		var teams = quests.teams();
		quests.tick();
		STATES.clear();
		h.assertValueEqual(run(host, "create RoadParty"), 1, "Создание партии");
		var party = teams.partyOf(host.getPlayer().getUUID());
		checkState(h, viewer, party, 0);
		h.assertValueEqual(run(viewer, "party list"), 0, "Закрытая партия в списке");
		h.assertFalse(suggested(viewer, party), "Закрытая партия в подсказках");
		h.assertValueEqual(run(viewer, "info " + party.id()), 0, "Чужие ранги и этапы");
		h.assertValueEqual(run(host, "info " + party.id()), 1, "Свои ранги и этапы");
		var id = guest.getPlayer().getUUID();
		run(host, "invite RoadGuest");
		h.assertTrue(teams.invitesFor(id).contains(party), "Нет приглашения");
		run(guest, "decline " + party.id());
		h.assertTrue(teams.invitesFor(id).isEmpty(), "Отказ");
		run(host, "invite RoadGuest");
		checkState(h, viewer, party, 0);
		run(guest, "accept " + party.id());
		h.assertTrue(party.isMember(id), "Приём приглашения из чата");
		checkState(h, viewer, party, 0);
		run(host, "settings free_to_join true");
		checkState(h, viewer, party, 2);
		h.assertValueEqual(run(viewer, "party list"), 1, "Открытая партия");
		h.assertTrue(suggested(viewer, party), "Нет открытой партии в подсказках");
		h.assertValueEqual(run(viewer, "info " + party.id()), 0, "Этапы открытой партии");
		run(guest, "party leave");
		checkState(h, viewer, party, 1);
		run(guest, "party join " + party.id());
		checkState(h, viewer, party, 2);
		run(host, "settings free_to_join false");
		checkState(h, viewer, party, 0);
		run(host, "settings free_to_join true");
		checkState(h, viewer, party, 2);
		run(host, "disband");
		h.assertTrue(teams.get(party.id()) == null, "Роспуск");
		checkState(h, viewer, party, 0);
		quests.tick();
		h.assertTrue(STATES.isEmpty(), "Повтор рассылки без изменений");
		h.succeed();
	}

	private static void checkState(GameTestHelper h, CommandSourceStack viewer, Team party, int members) {
		var quests = ServerQuests.get();
		quests.tick();
		for (var player : viewer.getServer().getPlayerList().getPlayers()) {
			var state = STATES.get(player.getUUID());
			h.assertTrue(state != null, "Нет пакета для " + player.getGameProfile().name());
			h.assertValueEqual(state.get("self").getAsString(), player.getStringUUID(), "Получатель");
			h.assertValueEqual(state.get("team"), quests.teamOf(player).toClientJson(), "Только своя партия");
			h.assertValueEqual(state.get("progress"), quests.progressOf(player).toJson(), "Только свой прогресс");
			var open = state.getAsJsonArray("open_parties");
			h.assertValueEqual(open.size(), members == 0 ? 0 : 1, "Список открытых партий");
			if (members != 0) {
				var row = open.get(0).getAsJsonObject();
				h.assertValueEqual(row.keySet(), Set.of("id", "name", "color", "members"), "Публичные поля");
				h.assertValueEqual(row.get("id").getAsString(), party.id().toString(), "Партия");
				h.assertValueEqual(row.get("members").getAsInt(), members, "Число участников");
			}
		}
		var outside = STATES.get(viewer.getPlayer().getUUID());
		h.assertTrue(outside.getAsJsonArray("invites").isEmpty(), "Постороннему ушло приглашение");
		STATES.clear();
	}
}
