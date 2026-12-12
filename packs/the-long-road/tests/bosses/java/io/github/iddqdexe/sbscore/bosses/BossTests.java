package io.github.iddqdexe.sbscore.bosses;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

// В 26.3 этот метод GameTestHelper подключает ServerPlayer через EmbeddedChannel без сетевого порта.
@SuppressWarnings("removal")
public class BossTests {
	private static final BlockPos POS = new BlockPos(2, 1, 2);
	private static final String[] EYES = {"wither_eye", "guardian_eye", "magical_eye"};

	// Каждый сценарий выполняется за один тик. Табло общее для всех тестов сервера.
	private static void removeBoard(GameTestHelper h) {
		var board = h.getLevel().getScoreboard();
		var previous = board.getObjective("tlr_eyes");
		if (previous != null) board.removeObjective(previous);
	}

	private static Objective reset(GameTestHelper h) {
		removeBoard(h);
		return h.getLevel().getScoreboard().addObjective("tlr_eyes", ObjectiveCriteria.DUMMY, Component.literal("Тест"),
				ObjectiveCriteria.RenderType.INTEGER, false, null);
	}

	private static void enable(Objective objective, int value) {
		objective.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly("#enabled"), objective).set(value);
	}

	private static void check(GameTestHelper h, Objective objective, String id, int expected) {
		var score = objective.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#" + id), objective);
		h.assertValueEqual(score == null ? 0 : score.value(), expected, id);
	}

	private static void kill(GameTestHelper h, LivingEntity target, DamageSource source) {
		h.hurt(target, source, 1000);
		h.assertTrue(target.isDeadOrDying(), "Моб выжил");
	}

	@GameTest
	public void owningLootDoesNotUnlockWins(GameTestHelper h) {
		var eyes = reset(h);
		enable(eyes, 1);
		var player = h.makeMockServerPlayerInLevel();
		player.addItem(new ItemStack(Items.NETHER_STAR));
		player.addItem(new ItemStack(Items.WET_SPONGE));
		player.addItem(new ItemStack(Items.TOTEM_OF_UNDYING));
		if (FabricLoader.getInstance().isModLoaded("endrem")) {
			for (String name : EYES) {
				var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("endrem", name));
				h.assertTrue(player.addItem(new ItemStack(item, 2)), "Добавлены два " + name);
			}
		}
		player.inventoryMenu.broadcastChanges();
		for (String name : EYES) check(h, eyes, name, 0);
		h.succeed();
	}

	@GameTest
	public void reloadKeepsProgressAndLoadsFunctions(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var eyes = reset(h);
		enable(eyes, 1);
		var player = h.makeMockServerPlayerInLevel();
		var hit = player.damageSources().playerAttack(player);
		kill(h, h.spawn(EntityTypes.WITHER_SKELETON, POS), hit);
		check(h, eyes, "wither_skulls", 1);
		kill(h, h.spawn(EntityTypes.WITHER, POS), hit);
		check(h, eyes, "wither_eye", 1);
		server.reloadResources(server.getPackRepository().getSelectedIds()).join();
		for (String name : EYES) {
			var id = Identifier.fromNamespaceAndPath("sbs_core", "bosses/" + name);
			h.assertTrue(server.getAdvancements().get(id) != null, "Не загрузилось достижение " + name);
			h.assertTrue(server.getFunctions().get(id).isPresent(), "Не загрузилась функция " + name);
		}
		if (FabricLoader.getInstance().isModLoaded("mr_true_ending")) {
			for (String function : new String[]{"true_ending:load", "true_ending:tick"}) {
				h.assertTrue(server.getFunctions().get(Identifier.parse(function)).isPresent(), function);
			}
		}
		kill(h, h.spawn(EntityTypes.WITHER_SKELETON, POS), hit);
		check(h, eyes, "wither_skulls", 2);
		kill(h, h.spawn(EntityTypes.WITHER, POS), hit);
		check(h, eyes, "wither_eye", 1);
		kill(h, h.spawn(EntityTypes.ELDER_GUARDIAN, POS), hit);
		check(h, eyes, "guardian_eye", 1);
		h.succeed();
	}

	@GameTest
	public void witherNeedsPlayerKillAndActivePack(GameTestHelper h) {
		var player = h.makeMockServerPlayerInLevel();
		var damage = h.getLevel().damageSources();
		removeBoard(h);
		kill(h, h.spawn(EntityTypes.WITHER, POS), damage.playerAttack(player));
		h.assertTrue(!player.entityTags().contains("wither_eye"), "Нет табло — нет вызова");
		var eyes = reset(h);
		kill(h, h.spawn(EntityTypes.WITHER, POS), damage.playerAttack(player));
		enable(eyes, 0);
		kill(h, h.spawn(EntityTypes.WITHER, POS), damage.playerAttack(player));
		enable(eyes, 1);
		kill(h, h.spawn(EntityTypes.WITHER, POS), damage.genericKill());
		kill(h, h.spawn(EntityTypes.WITHER_SKELETON, POS), damage.playerAttack(player));
		var boss = h.spawn(EntityTypes.WITHER, POS);
		h.hurt(boss, damage.playerAttack(player), 1);
		check(h, eyes, "wither_eye", 0);
		kill(h, boss, damage.playerAttack(player));
		check(h, eyes, "wither_eye", 1);
		h.assertTrue(player.removeTag("wither_eye"), "Выдача от лица победителя");
		kill(h, h.spawn(EntityTypes.WITHER, POS), damage.playerAttack(h.makeMockServerPlayerInLevel()));
		check(h, eyes, "wither_eye", 1);
		h.succeed();
	}

	@GameTest
	public void elderGuardianCreditsPlayerArrow(GameTestHelper h) {
		var eyes = reset(h);
		enable(eyes, 1);
		var first = h.makeMockServerPlayerInLevel();
		var second = h.makeMockServerPlayerInLevel();
		var damage = h.getLevel().damageSources();
		eyes.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly("#guardian_eye"), eyes).set(0);
		kill(h, h.spawn(EntityTypes.GUARDIAN, POS), damage.playerAttack(first));
		var abandoned = h.spawn(EntityTypes.ELDER_GUARDIAN, POS);
		h.hurt(abandoned, damage.playerAttack(first), 1);
		kill(h, abandoned, damage.mobAttack(h.spawn(EntityTypes.ZOMBIE, POS)));
		var elder = h.spawn(EntityTypes.ELDER_GUARDIAN, POS);
		h.hurt(elder, damage.playerAttack(first), 1);
		check(h, eyes, "guardian_eye", 0);
		kill(h, elder, damage.arrow(h.spawn(EntityTypes.ARROW, POS), second));
		check(h, eyes, "guardian_eye", 1);
		h.assertTrue(second.removeTag("guardian_eye"), "Решающий выстрел второго игрока");
		h.assertTrue(!first.removeTag("guardian_eye"), "Первый игрок не получает дубль");
		kill(h, h.spawn(EntityTypes.ELDER_GUARDIAN, POS), damage.playerAttack(first));
		check(h, eyes, "guardian_eye", 1);
		h.succeed();
	}

	@GameTest
	public void onlyRaidVictoryCountsForBothHeroes(GameTestHelper h) {
		var eyes = reset(h);
		enable(eyes, 1);
		var level = h.getLevel();
		var first = h.makeMockServerPlayerInLevel();
		var second = h.makeMockServerPlayerInLevel();
		kill(h, h.spawn(EntityTypes.EVOKER, POS), level.damageSources().playerAttack(first));
		first.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 200));
		check(h, eyes, "magical_eye", 0);

		// Восстанавливаем последнюю волну. Выбор героев и момент победы определяет сама Raid.tick.
		var center = h.absolutePos(POS);
		var poi = level.getPoiManager();
		poi.add(center, level.registryAccess().lookupOrThrow(Registries.POINT_OF_INTEREST_TYPE).getOrThrow(PoiTypes.HOME));
		try {
			poi.take(type -> type.is(PoiTypes.HOME), (type, pos) -> pos.equals(center), center, 1).orElseThrow();
			var raid = finalWave(center);
			for (var hero : new ServerPlayer[]{first, second}) {
				var raider = h.spawn(EntityTypes.PILLAGER, POS);
				raid.joinRaid(level, 3, raider, center, true);
				kill(h, raider, level.damageSources().playerAttack(hero));
			}
			for (int i = 0; i < 40; i++) raid.tick(level);
			check(h, eyes, "magical_eye", 0);
			raid.tick(level);
			h.assertTrue(raid.isVictory(), "Рейд выигран");
			h.assertTrue(second.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "Второй герой рейда");
			check(h, eyes, "magical_eye", 1);
			h.assertTrue(first.removeTag("magical_eye") ^ second.removeTag("magical_eye"), "Ровно один получатель");
		} finally {
			poi.remove(center);
		}
		h.succeed();
	}

	private static Raid finalWave(BlockPos center) {
		var state = JsonParser.parseString("""
				{"started":true,"active":true,"ticks_active":2000,"raid_omen_level":1,"groups_spawned":3,
				 "cooldown_ticks":0,"post_raid_ticks":0,"total_health":0,"group_count":3,"status":"ongoing",
				 "center":[%d,%d,%d],"heroes_of_the_village":[]}
				""".formatted(center.getX(), center.getY(), center.getZ()));
		return Raid.MAP_CODEC.codec().parse(JsonOps.INSTANCE, state).getOrThrow();
	}

	@GameTest
	public void skullsStopAfterThreePlayerKillsAcrossTeam(GameTestHelper h) {
		// В тестовом мире задаём оба исхода случайного броска перед обработчиком SBS Core.
		var phase = Identifier.fromNamespaceAndPath("tlr_bosses_test", "skulls");
		LootTableEvents.MODIFY_DROPS.addPhaseOrdering(phase, Event.DEFAULT_PHASE);
		LootTableEvents.MODIFY_DROPS.register(phase, (table, context, drops) -> {
			var mob = context.getOptional(LootContextParams.THIS_ENTITY);
			if (mob == null || !mob.entityTags().contains("skull_test")) return;
			drops.removeIf(stack -> stack.is(Items.WITHER_SKELETON_SKULL));
			if (mob.entityTags().contains("natural")) drops.add(new ItemStack(Items.WITHER_SKELETON_SKULL));
		});
		var eyes = reset(h);
		var damage = h.getLevel().damageSources();
		var melee = damage.playerAttack(h.makeMockServerPlayerInLevel());
		var ranged = damage.arrow(h.spawn(EntityTypes.ARROW, POS), h.makeMockServerPlayerInLevel());
		enable(eyes, 0);
		skeleton(h, melee, false, 0);
		enable(eyes, 1);
		skeleton(h, damage.genericKill(), false, 0);
		skeleton(h, damage.mobAttack(h.spawn(EntityTypes.ZOMBIE, POS)), false, 0);
		var live = h.spawn(EntityTypes.WITHER_SKELETON, POS);
		live.addTag("skull_test");
		h.hurt(live, melee, 1);
		live.dropFromLootTable(h.getLevel(), melee, true, live.getLootTable().orElseThrow(), stack -> {});
		kill(h, live, damage.genericKill());
		check(h, eyes, "wither_skulls", 0);
		skeleton(h, melee, false, 1);
		skeleton(h, ranged, true, 2);
		skeleton(h, ranged, false, 3);
		skeleton(h, melee, false, 3);
		skeleton(h, melee, true, 4);
		check(h, eyes, "wither_skulls", 3);
		h.succeed();
	}

	private static void skeleton(GameTestHelper h, DamageSource hit, boolean natural, int expected) {
		var target = h.spawn(EntityTypes.WITHER_SKELETON, POS);
		target.addTag("skull_test");
		if (natural) target.addTag("natural");
		kill(h, target, hit);
		int total = h.findEntities(EntityTypes.ITEM, 2, 1, 2, 3).stream()
				.filter(drop -> drop.getItem().is(Items.WITHER_SKELETON_SKULL))
				.mapToInt(drop -> drop.getItem().getCount()).sum();
		h.assertValueEqual(total, expected, "Всего выпало черепов");
	}
}
