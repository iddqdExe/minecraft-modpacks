package io.github.iddqdexe.sbscore.eyes;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

import static io.github.iddqdexe.sbscore.eyes.CombatGear.ARMOR;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** Серверные поправки The Long Road. Не меняют компоненты предметов и базовые атрибуты игрока. */
public final class IslandEquipment {
	private static final Identifier BONUS = Identifier.parse("sbs_core:holy_isles");
	private static final Set<String> TOOLS = Set.of("pickaxe", "axe", "shovel", "trowel");
	private static final Set<String> MELEE = Set.of("shortsword", "hammer", "pike");

	private IslandEquipment() {}

	public static void register() {
		ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, before, after) -> {
			if (entity instanceof ServerPlayer player && (slot == EquipmentSlot.MAINHAND || ARMOR.contains(slot))) {
				update(player, player.level());
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ServerPlayer player) update(player, level);
			else if (entity instanceof LivingEntity mob) IslandBalance.onLoad(mob, level);
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, oldLevel, level) -> {
			update(player, level);
			if (IslandBalance.isles(level)) {
				player.sendSystemMessage(Component.translatable("hint.sbs_core.island_gear"));
			}
		});
	}

	private enum Tier {
		ZANITE(1, 1, 1, 0.10), ARKENIUM(1.25, 1, 2, 0.20), GRAVITITE(0.5, 1, 2, 0.30);

		final double armor, toughness, damage, speed;

		Tier(double armor, double toughness, double damage, double speed) {
			this.armor = armor;
			this.toughness = toughness;
			this.damage = damage;
			this.speed = speed;
		}

		static Tier from(Identifier id) {
			if (!id.getNamespace().equals("aether_ii")) return null;
			String path = id.getPath();
			if (path.startsWith("zanite_")) return ZANITE;
			if (path.startsWith("arkenium_")) return ARKENIUM;
			if (path.startsWith("gravitite_")) return GRAVITITE;
			return null;
		}
	}

	private static final class Protection {
		double armor, toughness;

		void add(ItemStack stack, EquipmentSlot slot, boolean isles) {
			if (stack.isEmpty()) return;
			Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (id.getNamespace().equals("aether_ii")) {
				if (!isles) return;
				Tier tier = Tier.from(id);
				if (tier != null) {
					armor += tier.armor;
					toughness += tier.toughness;
				}
				return;
			}
			boolean echo = id.getNamespace().equals("smithing_progression") && id.getPath().startsWith("echo_");
			boolean exo = id.getNamespace().equals("oritech") && id.getPath().startsWith("exo_");
			boolean stellar = CombatGear.origin(stack) == CombatGear.Origin.STELLARITY;
			if (!isles && !echo && !exo && !stellar) return;
			// Только собственный вклад вещи. В смешанном комплекте суммируем изменения по слотам.
			double base = switch (slot) {
				case CHEST -> 8;
				case LEGS -> 6;
				default -> 3;
			};
			// Например, у поножей эха два вклада (7 и 0,5). Цель задаём один раз на всю вещь.
			var own = new Protection();
			stack.forEachModifier(slot, (attribute, modifier) -> {
				if (modifier.operation() != ADD_VALUE || modifier.amount() <= 0) return;
				if (attribute.equals(Attributes.ARMOR)) own.armor += modifier.amount();
				if (attribute.equals(Attributes.ARMOR_TOUGHNESS)) own.toughness += modifier.amount();
			});
			double points = own.armor;
			if (echo || exo) points = base + 0.25;
			if (stellar && !isles) points = base + 0.75;
			double hardness = exo ? 3 : stellar && !isles ? 4 : own.toughness;
			armor += (isles ? points * 0.75 : points) - own.armor;
			toughness += (isles ? hardness * 0.50 : hardness) - own.toughness;
		}
	}

	private static void update(ServerPlayer player, ServerLevel level) {
		var protection = new Protection();
		double damage = 0, speed = 0;
		if (EyeRule.enabled(level)) {
			boolean isles = IslandBalance.isles(level);
			for (var slot : ARMOR) protection.add(player.getItemBySlot(slot), slot, isles);
			damage = CombatGear.weaponAdjustment(player.getMainHandItem());
			Identifier id = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem());
			Tier tier = isles ? Tier.from(id) : null;
			if (tier != null) {
				String kind = id.getPath().substring(id.getPath().indexOf('_') + 1);
				if (TOOLS.contains(kind)) speed = tier.speed;
				if (TOOLS.contains(kind) || MELEE.contains(kind)) damage = tier.damage;
			}
		}
		apply(player, Attributes.ARMOR, protection.armor);
		apply(player, Attributes.ARMOR_TOUGHNESS, protection.toughness);
		apply(player, Attributes.ATTACK_DAMAGE, damage);
		apply(player, Attributes.BLOCK_BREAK_SPEED, speed);
	}

	private static void apply(ServerPlayer player, Holder<Attribute> key, double amount) {
		var attribute = player.getAttribute(key);
		if (attribute == null) return;
		if (amount == 0) {
			attribute.removeModifier(BONUS);
		} else {
			attribute.addOrUpdateTransientModifier(new AttributeModifier(BONUS, amount,
					key.equals(Attributes.BLOCK_BREAK_SPEED) ? ADD_MULTIPLIED_BASE : ADD_VALUE));
		}
	}
}
