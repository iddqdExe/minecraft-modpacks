package io.github.iddqdexe.sbscore.loot;

import io.github.iddqdexe.sbscore.SbsCore;
import io.github.iddqdexe.sbscore.eyes.CombatGear;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/**
 * Чистка лута сундуков, археологии и хранилищ испытаний.
 *
 * <p>Работает с уже выпавшими предметами (LootTableEvents.MODIFY_DROPS), поэтому покрывает таблицы
 * ванили и любых модов, как бы в них ни были записаны предметы и чары:
 * <ul>
 *   <li>ценное сырьё заменяется сырьём попроще (железо и золото → медь, алмаз → лазурит, изумруд → аметист,
 *       незерит → кварц), золотые яблоки → обычные;</li>
 *   <li>железное, кольчужное, алмазное и незеритовое снаряжение → медное того же вида, износ сохраняется;</li>
 *   <li>чары снимаются со всех предметов, зачарованная книга становится обычной.</li>
 * </ul>
 * Мастерские Smithing Progression ({@code smithing_progression:chests/*}) не трогаем: это часть его лестницы ступеней.
 */
public final class ChestLoot {
	/** Типы таблиц, которые выдают лут контейнеров. GENERIC (ALL_PARAMS) — таблицы модов без указанного типа. */
	private static final List<ContextKeySet> CONTAINER_SETS = List.of(
			LootContextParamSets.CHEST,
			LootContextParamSets.ARCHAEOLOGY,
			LootContextParamSets.VAULT,
			LootContextParamSets.ALL_PARAMS
	);

	/** Папки таблиц, которые к контейнерам не относятся, даже если тип не указан. */
	private static final List<String> SKIPPED_PATHS = List.of(
			"blocks/", "entities/", "gameplay/", "shearing/", "equipment/", "brush/", "carve/", "till/", "harvest/",
			"charged_creeper/", "dispensers/", "spawners/"
	);

	private static final String[][] RAW = {
			{"iron_ingot", "copper_ingot"},
			{"iron_nugget", "copper_nugget"},
			{"raw_iron", "raw_copper"},
			{"iron_block", "copper_block"},
			{"raw_iron_block", "raw_copper_block"},
			{"gold_ingot", "copper_ingot"},
			{"gold_nugget", "copper_nugget"},
			{"raw_gold", "raw_copper"},
			{"gold_block", "copper_block"},
			{"raw_gold_block", "raw_copper_block"},
			{"diamond", "lapis_lazuli"},
			{"diamond_block", "lapis_block"},
			{"emerald", "amethyst_shard"},
			{"emerald_block", "amethyst_block"},
			{"netherite_ingot", "quartz"},
			{"netherite_scrap", "quartz"},
			{"golden_apple", "apple"},
			{"enchanted_golden_apple", "apple"},
	};

	private static final String[] GEAR_MATERIALS = {"iron", "chainmail", "diamond", "netherite"};
	private static final String[] GEAR_KINDS = {
			"sword", "pickaxe", "axe", "shovel", "hoe", "spear",
			"helmet", "chestplate", "leggings", "boots", "horse_armor", "nautilus_armor"
	};

	private static volatile Map<Item, Item> raw;
	private static volatile Map<Item, Item> gear;

	private ChestLoot() {
	}

	public static void modifyDrops(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		if (drops.isEmpty() || !isContainerLoot(table)) {
			return;
		}
		ensureMaps();
		drops.replaceAll(ChestLoot::convert);
	}

	private static boolean isContainerLoot(Holder<LootTable> table) {
		if (!CONTAINER_SETS.contains(table.value().getParamSet())) {
			return false;
		}
		Optional<ResourceKey<LootTable>> key = table.unwrapKey();
		if (key.isEmpty()) {
			return true;
		}
		Identifier id = key.get().identifier();
		if (id.getNamespace().equals("smithing_progression") && id.getPath().startsWith("chests/")) {
			return false;
		}
		for (String path : SKIPPED_PATHS) {
			if (id.getPath().startsWith(path)) {
				return false;
			}
		}
		return true;
	}

	static ItemStack convert(ItemStack stack) {
		// Уникальные вещи Stellarity построены на обычных мечах и железной броне.
		// Вложенные таблицы могут быть частью обычного сундука, поэтому проверяем сам предмет.
		if (stack.isEmpty() || !CombatGear.stellarId(stack).isEmpty()) {
			return stack;
		}
		Item item = stack.getItem();

		Item rawTarget = raw.get(item);
		if (rawTarget != null) {
			return new ItemStack(rawTarget, stack.getCount());
		}
		if (stack.is(Items.ENCHANTED_BOOK)) {
			return new ItemStack(Items.BOOK, stack.getCount());
		}

		ItemStack result = stack;
		Item gearTarget = gear.get(item);
		if (gearTarget != null) {
			// Износ переносим долей: у медных вещей прочность меньше
			float wear = stack.isDamageableItem() ? (float) stack.getDamageValue() / stack.getMaxDamage() : 0.0F;
			result = stack.transmuteCopy(gearTarget, stack.getCount());
			if (result.isDamageableItem()) {
				int max = result.getMaxDamage();
				result.setDamageValue(Math.min(max - 1, Math.round(wear * max)));
			}
		}
		if (result.isEnchanted()) {
			EnchantmentHelper.setEnchantments(result, ItemEnchantments.EMPTY);
		}
		return result;
	}

	/** Таблицы собираем при первом луте: к этому времени реестр предметов заполнен. */
	private static synchronized void ensureMaps() {
		if (raw != null) {
			return;
		}
		Map<Item, Item> rawMap = new HashMap<>();
		for (String[] pair : RAW) {
			put(rawMap, pair[0], pair[1]);
		}
		Map<Item, Item> gearMap = new HashMap<>();
		for (String material : GEAR_MATERIALS) {
			for (String kind : GEAR_KINDS) {
				put(gearMap, material + "_" + kind, "copper_" + kind);
			}
		}
		gear = gearMap;
		raw = rawMap;
		SbsCore.LOGGER.info("Замены лута сундуков: сырьё {}, снаряжение {}", rawMap.size(), gearMap.size());
	}

	private static void put(Map<Item, Item> map, String from, String to) {
		Optional<Holder.Reference<Item>> source = BuiltInRegistries.ITEM.get(Identifier.withDefaultNamespace(from));
		Optional<Holder.Reference<Item>> target = BuiltInRegistries.ITEM.get(Identifier.withDefaultNamespace(to));
		if (source.isPresent() && target.isPresent()) {
			map.put(source.get().value(), target.get().value());
		}
	}
}
