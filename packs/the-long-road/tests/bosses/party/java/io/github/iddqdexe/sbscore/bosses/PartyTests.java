package io.github.iddqdexe.sbscore.bosses;

import static io.github.iddqdexe.sbscore.bosses.Battles.POS;
import static io.github.iddqdexe.sbscore.bosses.Battles.kill;

import com.mojang.authlib.GameProfile;
import io.github.iddqdexe.sbscore.SbsCore;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

public class PartyTests {
	private static final List<String> BOSSES = List.of("wither_eye", "guardian_eye", "magical_eye");
	private static final List<String> TRIALS = List.of("black_eye", "cold_eye", "corrupted_eye", "cryptic_eye",
			"cursed_eye", "evil_eye", "lost_eye", "nether_eye", "old_eye", "rogue_eye", "undead_eye", "witch_eye");
	private static final Map<String, String> OPTIONAL = Map.of(
			"evil_eye", "create", "corrupted_eye", "oritech", "cryptic_eye", "powah");

	// Два подключения по образцу GameTestHelper, с разными именами и учётом сообщений tellraw.
	private static final class Hero extends ServerPlayer {
		int messages;

		Hero(MinecraftServer server, CommonListenerCookie cookie) {
			super(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
		}

		@Override
		public void sendSystemMessage(Component text, boolean overlay) {
			if (text.getString().startsWith("Команда открыла ")) messages++;
			super.sendSystemMessage(text, overlay);
		}
	}

	private static Hero connect(MinecraftServer server, String name) {
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		var hero = new Hero(server, cookie);
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, hero, cookie);
		hero.setGameMode(GameType.SURVIVAL);
		return hero;
	}

	@GameTest(maxTicks = 600)
	public void sharedVictories(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var first = connect(server, "Builder");
		var second = connect(server, "Scout");
		// Стоим вдали от добычи, чтобы проверять землю и инвентари раздельно.
		var camp = Vec3.atCenterOf(h.absolutePos(POS.offset(8, 1, 0)));
		first.snapTo(camp);
		second.snapTo(camp.add(1, 0, 0));
		new Party(h, server, first, second).run();
	}

	private record Party(GameTestHelper h, MinecraftServer server, Hero first, Hero second) {
		private void score(String id, int expected) {
			var board = server.getScoreboard();
			var eyes = board.getObjective("tlr_eyes");
			h.assertTrue(eyes != null, "Нет tlr_eyes");
			var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + id), eyes);
			h.assertValueEqual(score == null ? 0 : score.value(), expected, "#" + id);
		}

		private void resources() {
			score("enabled", 1);
			// Отсутствие случайной награды за один бой не доказывает, что её отключили.
			for (var mob : List.of("wither", "elder_guardian", "evoker")) {
				var path = Identifier.parse("endrem:loot_table/minecraft/entities/" + mob + ".json");
				var resources = server.getResourceManager();
				h.assertTrue(resources.getResourceStack(path).stream().anyMatch(r -> r.sourcePackId().equals("endrem")),
						"Нет исходного ресурса End Remastered " + path);
				var winner = resources.getResource(path).orElseThrow();
				h.assertValueEqual(winner.sourcePackId(), "file/sbs-core", "Источник таблицы " + path);
			}
			for (var mod : List.of("sbs_core", "aether_ii", "mekanism", "endrem", "mr_true_ending")) {
				var metadata = FabricLoader.getInstance().getModContainer(mod).orElseThrow().getMetadata();
				h.assertValueEqual(metadata.getId(), mod, "ID мода");
			}
			for (var id : List.of("true_ending:load", "true_ending:tick", "sbs_core:eyes/load", "sbs_core:eyes/grant")) {
				h.assertTrue(server.getFunctions().get(Identifier.parse(id)).isPresent(), id);
			}
			for (var id : BOSSES) {
				var victory = Identifier.parse("sbs_core:bosses/" + id);
				h.assertTrue(server.getFunctions().get(victory).isPresent(), "Нет обработчика " + id);
				h.assertTrue(server.getAdvancements().get(victory) != null, "Нет достижения " + id);
				grant(id);
			}
			int loaded = 0;
			for (var id : TRIALS) {
				var dependency = OPTIONAL.get(id);
				boolean expected = dependency == null || FabricLoader.getInstance().isModLoaded(dependency);
				boolean present = server.getAdvancements().get(Identifier.parse("sbs_core:eyes/" + id)) != null;
				h.assertValueEqual(present, expected, "Загружено испытание " + id);
				if (present) loaded++;
				grant(id);
			}
			SbsCore.LOGGER.info("Данные загружены: #enabled=1, победы {}, испытания {}, функции выдачи {}",
					BOSSES.size(), loaded, BOSSES.size() + TRIALS.size());
		}

		private void grant(String id) {
			var path = "eyes/grant/" + id;
			h.assertTrue(server.getFunctions().get(Identifier.parse("sbs_core:" + path)).isPresent(), "Нет " + path);
			var resource = Identifier.parse("sbs_core:function/" + path + ".mcfunction");
			var sources = server.getResourceManager().getResourceStack(resource).stream().map(r -> r.sourcePackId()).toList();
			h.assertValueEqual(sources, List.of("sbs_core"), "Источники " + path);
		}

		private Item eye(String id) {
			return BuiltInRegistries.ITEM.getOptional(Identifier.parse("endrem:" + id)).orElseThrow();
		}

		private void check(String... opened) {
			var expected = List.of(opened);
			for (var ids : List.of(BOSSES, TRIALS)) {
				for (var id : ids) {
					int count = expected.contains(id) ? 1 : 0;
					score(id, count);
					var item = eye(id);
					int total = first.getInventory().countItem(item) + second.getInventory().countItem(item);
					h.assertValueEqual(total, count, "У команды endrem:" + id);
					if (BOSSES.contains(id)) h.assertValueEqual(dropped(item), 0, "Лишний дроп " + id);
				}
			}
			score("exotic_eye", 0);
			for (Hero hero : List.of(first, second)) {
				h.assertValueEqual(hero.messages, opened.length, "Оповещения " + hero.getScoreboardName());
			}
		}

		private int dropped(Item item) {
			return h.findEntities(EntityTypes.ITEM, 2, 1, 2, 3).stream()
					.filter(drop -> drop.getItem().is(item)).mapToInt(drop -> drop.getItem().getCount()).sum();
		}

		private void skeleton(DamageSource source, int number) {
			int before = dropped(Items.WITHER_SKELETON_SKULL);
			kill(h, h.spawn(EntityTypes.WITHER_SKELETON, POS), source);
			int skulls = dropped(Items.WITHER_SKELETON_SKULL) - before;
			if (number <= 3) h.assertValueEqual(skulls, 1, "Череп за убийство №" + number);
			score("wither_skulls", Math.min(number, 3));
			SbsCore.LOGGER.info("Скелет №{}, выпало черепов {}, общий счёт {}", number, skulls, Math.min(number, 3));
		}

		private void run() {
			resources();
			check();
			score("wither_skulls", 0);
			var damage = h.getLevel().damageSources();
			var melee = damage.playerAttack(first);
			var shot = damage.arrow(h.spawn(EntityTypes.ARROW, POS), second);

			kill(h, h.spawn(EntityTypes.WITHER_SKELETON, POS), damage.genericKill());
			score("wither_skulls", 0);
			skeleton(melee, 1);
			skeleton(shot, 2);
			kill(h, h.spawn(EntityTypes.WITHER, POS), damage.genericKill());
			kill(h, h.spawn(EntityTypes.GUARDIAN, POS), melee);
			var abandoned = h.spawn(EntityTypes.ELDER_GUARDIAN, POS);
			h.hurt(abandoned, melee, 1);
			kill(h, abandoned, damage.mobAttack(h.spawn(EntityTypes.ZOMBIE, POS)));
			kill(h, h.spawn(EntityTypes.EVOKER, POS), melee);
			first.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 200));
			CriteriaTriggers.CONSTRUCT_BEACON.trigger(first, 0);
			check();
			SbsCore.LOGGER.info("Ложных зачётов нет. До побед на земле {} wither_eye, {} guardian_eye и {} magical_eye",
					dropped(eye("wither_eye")), dropped(eye("guardian_eye")), dropped(eye("magical_eye")));
			first.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);

			// Прогресс испытания и трёх побед должен пережить одну и ту же перезагрузку.
			CriteriaTriggers.CONSTRUCT_BEACON.trigger(first, 1);
			check("old_eye");
			var wither = h.spawn(EntityTypes.WITHER, POS);
			h.hurt(wither, damage.playerAttack(second), 1);
			check("old_eye");
			int loose = dropped(eye("wither_eye"));
			kill(h, wither, melee);
			SbsCore.LOGGER.info("Добыча Иссушителя на земле: ещё {} wither_eye", dropped(eye("wither_eye")) - loose);
			check("old_eye", "wither_eye");
			h.assertValueEqual(first.getInventory().countItem(eye("wither_eye")), 1, "Иссушителя добил первый");

			var elder = h.spawn(EntityTypes.ELDER_GUARDIAN, POS);
			h.hurt(elder, melee, 1);
			check("old_eye", "wither_eye");
			loose = dropped(eye("guardian_eye"));
			kill(h, elder, shot);
			SbsCore.LOGGER.info("Добыча Древнего стража на земле: ещё {} guardian_eye", dropped(eye("guardian_eye")) - loose);
			check("old_eye", "wither_eye", "guardian_eye");
			h.assertValueEqual(second.getInventory().countItem(eye("guardian_eye")), 1, "Стража добил второй");

			Battles.raid(h, first, second, () -> check("old_eye", "wither_eye", "guardian_eye"));
			checkAll();
			repeat();
			awaitReload(server.reloadResources(server.getPackRepository().getSelectedIds()));
		}

		private void checkAll() {
			check("old_eye", "wither_eye", "guardian_eye", "magical_eye");
			SbsCore.LOGGER.info("Ока команды {} + {}, оповещения {} и {}", inventory(first), inventory(second), first.messages, second.messages);
		}

		private List<String> inventory(Hero hero) {
			return BOSSES.stream().filter(id -> hero.getInventory().countItem(eye(id)) > 0).toList();
		}

		private void repeat() {
			var damage = h.getLevel().damageSources();
			kill(h, h.spawn(EntityTypes.WITHER, POS), damage.playerAttack(second));
			kill(h, h.spawn(EntityTypes.ELDER_GUARDIAN, POS), damage.playerAttack(first));
			first.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);
			second.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);
			Battles.raid(h, second, first, this::checkAll);
			CriteriaTriggers.CONSTRUCT_BEACON.trigger(second, 1);
			checkAll();
		}

		private void awaitReload(CompletableFuture<Void> reload) {
			if (!reload.isDone()) {
				h.runAfterDelay(1, () -> awaitReload(reload));
				return;
			}
			reload.join();
			// minecraft:load выполняется на следующем тике. Счёт проверяем до повторных событий.
			h.runAfterDelay(2, () -> {
				resources();
				checkAll();
				score("wither_skulls", 2);
				skeleton(first.damageSources().playerAttack(first), 3);
				skeleton(second.damageSources().playerAttack(second), 4);
				repeat();
				var ball = h.spawn(EntityTypes.SNOWBALL, POS);
				ball.snapTo(second.position().add(21, 0, 0));
				CriteriaTriggers.TARGET_BLOCK_HIT.trigger(second, ball, ball.position(), 15);
				check("old_eye", "wither_eye", "guardian_eye", "magical_eye", "rogue_eye");
				SbsCore.LOGGER.info("После reload прогресс сохранён, повторных выдач нет, открыто новое Око rogue_eye");
				server.getPlayerList().remove(first);
				server.getPlayerList().remove(second);
				h.succeed();
			});
		}
	}
}
