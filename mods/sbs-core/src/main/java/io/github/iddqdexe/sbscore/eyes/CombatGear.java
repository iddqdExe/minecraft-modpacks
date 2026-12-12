package io.github.iddqdexe.sbscore.eyes;

import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** Боевая прогрессия The Long Road. Не переписываем предметы, модули и эффекты комплектов. */
public final class CombatGear {
	static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
			EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final Set<String> STELLAR = Set.of("champion", "floral", "hallowed", "shulker");
	private static final Set<String> ENDERITE = Set.of("enderite_helmet", "enderite_chestplate", "enderite_leggings",
			"enderite_boots", "enderite_elytra");

	private CombatGear() {}

	public static String stellarId(ItemStack stack) {
		var model = stack.get(DataComponents.ITEM_MODEL);
		if (model == null || !model.getNamespace().equals("stellarity")) return "";
		var data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? "" : data.copyTag().getStringOr("stellarity:item", "");
	}

	enum Origin { OTHER, STELLARITY, ENDERITE }

	static Origin origin(ItemStack stack) {
		if (stack.isEmpty()) return Origin.OTHER;
		var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (id.getNamespace().equals("enderitemod") && ENDERITE.contains(id.getPath())) return Origin.ENDERITE;
		String name = stellarId(stack);
		int split = name.indexOf('_');
		if (split > 0 && STELLAR.contains(name.substring(0, split))) {
			switch (name.substring(split + 1)) {
				case "chestplate", "helmet", "leggings", "boots": return Origin.STELLARITY;
			}
		}
		return Origin.OTHER;
	}

	static double weaponAdjustment(ItemStack hand) {
		if (hand.isEmpty()) return 0;
		var id = BuiltInRegistries.ITEM.getKey(hand.getItem());
		if (id.getNamespace().equals("mekanism")) {
			// Ограничиваем только собственную прибавку инструмента. Сила и аугментации работают отдельно.
			int limit = switch (id.getPath()) {
				case "atomic_disassembler" -> 8;
				case "meka_tool" -> 9;
				default -> 0;
			};
			if (limit == 0) return 0;
			double[] attack = {0};
			hand.forEachModifier(EquipmentSlot.MAINHAND, (attribute, mod) -> {
				if (attribute.equals(Attributes.ATTACK_DAMAGE) && mod.operation() == ADD_VALUE) attack[0] += mod.amount();
			});
			return Math.min(0, limit - attack[0]);
		}
		return switch (stellarId(hand)) {
			case "shulker_sword" -> 2.25;
			case "shulker_axe", "shulker_spear" -> 2;
			case "dragonblade", "prismember", "stellar_striker" -> 3;
			case "tamaris" -> 3.5;
			default -> 0;
		};
	}

	private static boolean combat(DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& (source.getEntity() instanceof LivingEntity || source.is(DamageTypeTags.IS_PROJECTILE)
				|| source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.DRAGON_BREATH)
				|| source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC));
	}

	public static float shieldScale(LivingEntity wearer, DamageSource source) {
		if (!(wearer instanceof ServerPlayer player) || !combat(source) || !EyeRule.enabled(player.level())) return 1;
		if (IslandBalance.isles(player.level())) return 0.10F;
		return player.level().dimension() == Level.END ? 0.20F : 0.25F;
	}

	// После брони, сопротивления и чар. Увеличение опасности проверяется на каждом попадании,
	// чтобы победа сразу меняла условия для обоих игроков, даже если они не сменили броню.
	public static float afterProtection(float damage, LivingEntity target, DamageSource source) {
		if (!(target instanceof ServerPlayer player) || damage <= 0 || !combat(source)) return damage;
		var level = player.level();
		if (!EyeRule.enabled(level) || IslandBalance.isles(level)) return damage;
		boolean lateEnd = level.dimension() == Level.END && EnderiteGate.dragonDefeated(level);
		float factor = 1;
		for (var slot : ARMOR) {
			factor += switch (origin(player.getItemBySlot(slot))) {
				case ENDERITE -> -0.085F;
				case STELLARITY -> -0.0625F;
				case OTHER -> lateEnd ? (source.is(DamageTypeTags.BYPASSES_ARMOR) ? 0.10F : 0.18F) : 0;
			};
		}
		return damage * factor;
	}
}
