package io.github.iddqdexe.sbscore.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.Tool;

/** Доли исходных характеристик. Учитываем только предметы ранних ступеней сборки. */
enum EarlyGear {
	FLINT(0.5F), LEATHER(0.5F), STONE(0.6F), COPPER(0.7F), CHAINMAIL(0.85F);

	static final Map<String, EarlyGear> ITEMS;

	static {
		var items = new HashMap<String, EarlyGear>();
		for (var type : List.of("pickaxe", "axe", "shovel", "hoe", "sword", "spear")) {
			items.put("smithing_progression:flint_" + type, FLINT);
			items.put("minecraft:stone_" + type, STONE);
			items.put("minecraft:copper_" + type, COPPER);
		}
		items.put("smithing_progression:flint_grind_wheel_dresser", FLINT);
		items.put("smithing_progression:copper_smithing_hammer", COPPER);
		for (var piece : List.of("helmet", "chestplate", "leggings", "boots")) {
			items.put("minecraft:leather_" + piece, LEATHER);
			items.put("minecraft:copper_" + piece, COPPER);
			items.put("minecraft:chainmail_" + piece, CHAINMAIL);
		}
		ITEMS = Map.copyOf(items);
	}

	private final float factor;

	EarlyGear(float factor) {
		this.factor = factor;
	}

	int durability(int maxDamage) {
		return Math.max(1, Math.round(maxDamage * factor));
	}

	float speed(float speed) {
		return speed * factor;
	}

	private Tool scale(Tool tool) {
		var rules = tool.rules().stream().map(rule -> new Tool.Rule(rule.blocks(),
				rule.speed().map(this::speed), rule.correctForDrops())).toList();
		return new Tool(rules, speed(tool.defaultMiningSpeed()), tool.damagePerBlock(), tool.canDestroyBlocksInCreative());
	}

	static void modify(DefaultItemComponentEvents.ModifyContext context) {
		ITEMS.forEach((id, gear) -> BuiltInRegistries.ITEM.get(Identifier.parse(id))
				.ifPresent(holder -> context.modify(holder.value(), gear::apply)));
	}

	private void apply(DataComponentMap.Builder builder) {
		var components = builder.build();
		var max = components.get(DataComponents.MAX_DAMAGE);
		if (max != null) builder.set(DataComponents.MAX_DAMAGE, durability(max));
		var tool = components.get(DataComponents.TOOL);
		if (tool != null) builder.set(DataComponents.TOOL, scale(tool));
	}
}
