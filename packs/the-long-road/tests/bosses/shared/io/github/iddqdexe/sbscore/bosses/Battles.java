package io.github.iddqdexe.sbscore.bosses;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.raid.Raid;

final class Battles {
	static final BlockPos POS = new BlockPos(2, 1, 2);

	private Battles() {}

	static void kill(GameTestHelper h, LivingEntity target, DamageSource source) {
		h.hurt(target, source, 1000);
		h.assertTrue(target.isDeadOrDying(), "Моб выжил");
	}

	static void raid(GameTestHelper h, ServerPlayer first, ServerPlayer second, Runnable beforeVictory) {
		var level = h.getLevel();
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
			beforeVictory.run();
			raid.tick(level);
			h.assertTrue(raid.isVictory(), "Рейд выигран");
			h.assertTrue(first.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "Первый герой рейда");
			h.assertTrue(second.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "Второй герой рейда");
		} finally {
			poi.remove(center);
		}
	}

	private static Raid finalWave(BlockPos center) {
		var state = JsonParser.parseString("""
				{"started":true,"active":true,"ticks_active":2000,"raid_omen_level":1,"groups_spawned":3,
				 "cooldown_ticks":0,"post_raid_ticks":0,"total_health":0,"group_count":3,"status":"ongoing",
				 "center":[%d,%d,%d],"heroes_of_the_village":[]}
				""".formatted(center.getX(), center.getY(), center.getZ()));
		return Raid.MAP_CODEC.codec().parse(JsonOps.INSTANCE, state).getOrThrow();
	}
}
