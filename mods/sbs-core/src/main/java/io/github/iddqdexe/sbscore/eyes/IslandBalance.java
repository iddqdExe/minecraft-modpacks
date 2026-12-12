package io.github.iddqdexe.sbscore.eyes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** Изменения боёв действуют в Святых островах при активных правилах сборки. */
public final class IslandBalance {
	private static final Identifier ISLES = Identifier.parse("aether_ii:aether_holy_isles");
	private static final Identifier ISLAND_MOB = Identifier.parse("sbs_core:island_mob");
	private static final Identifier BOSS = Identifier.parse("sbs_core:slider_fight");

	private IslandBalance() {}

	public static boolean isles(ServerLevel level) {
		return level.dimension().identifier().equals(ISLES) && EyeRule.enabled(level);
	}

	static void onLoad(LivingEntity mob, ServerLevel level) {
		if (!isles(level)) return;
		var type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
		if (!type.getNamespace().equals("aether_ii")) return;
		boolean ruins;
		switch (type.getPath()) {
			case "mimic", "sentry_golem" -> ruins = true;
			case "cockatrice", "carrion_sprout", "bladeshroom_hunter", "arkenium_taluton" -> ruins = false;
			default -> { return; }
		}
		var health = mob.getAttribute(Attributes.MAX_HEALTH);
		if (health == null || health.hasModifier(ISLAND_MOB)) return;
		float ratio = mob.getHealth() / mob.getMaxHealth();
		health.addPermanentModifier(new AttributeModifier(ISLAND_MOB, ruins ? 0.35 : 0.20, ADD_MULTIPLIED_BASE));
		mob.setHealth(ratio * mob.getMaxHealth());
		var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attack != null) {
			attack.addOrReplacePermanentModifier(new AttributeModifier(ISLAND_MOB, ruins ? 0.25 : 0.15, ADD_MULTIPLIED_BASE));
		}
	}

	// Состав группы фиксируется при пробуждении. Выход или нокаут игрока не лечит босса.
	public static void start(LivingEntity boss) {
		if (!(boss.level() instanceof ServerLevel level) || !isles(level)) return;
		var room = SliderReward.roomBounds(boss);
		var interior = room == null ? null : room.deflate(1.0);
		boolean pair = interior != null && level.players().stream()
				.filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && interior.contains(p.position()))
				.limit(2).count() == 2;
		var health = boss.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) health.addOrReplacePermanentModifier(new AttributeModifier(BOSS, pair ? 140 : 35, ADD_VALUE));
	}

	// Исходная формула ускорения Slider рассчитана на шкалу 0–350.
	public static float scaledHealth(LivingEntity boss, float health) {
		var max = boss.getAttribute(Attributes.MAX_HEALTH);
		return max != null && max.hasModifier(BOSS) ? 350.0F * health / boss.getMaxHealth() : health;
	}
}
