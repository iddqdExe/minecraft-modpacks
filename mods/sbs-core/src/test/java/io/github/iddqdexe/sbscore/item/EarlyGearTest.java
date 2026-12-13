package io.github.iddqdexe.sbscore.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EarlyGearTest {
	@ParameterizedTest
	@CsvSource({
			"smithing_progression:flint_pickaxe, 59, 30, 2, 1",
			"smithing_progression:flint_spear, 59, 30, 0, 0",
			"smithing_progression:flint_grind_wheel_dresser, 84, 42, 0, 0",
			"minecraft:leather_helmet, 55, 28, 0, 0",
			"minecraft:stone_axe, 131, 79, 4, 2.4",
			"minecraft:copper_chestplate, 176, 123, 0, 0",
			"minecraft:copper_shovel, 190, 133, 5, 3.5",
			"smithing_progression:copper_smithing_hammer, 190, 133, 5, 3.5",
			"minecraft:chainmail_boots, 195, 166, 0, 0"
	})
	void scalesEarlyEquipment(String id, int max, int expected, float speed, float result) {
		var gear = EarlyGear.ITEMS.get(id);
		assertEquals(expected, gear.durability(max));
		assertEquals(1, gear.durability(1));
		assertEquals(result, gear.speed(speed), 0.00001F);
	}

	@ParameterizedTest
	@ValueSource(strings = {"minecraft:iron_pickaxe", "minecraft:diamond_helmet", "minecraft:flint_and_steel",
			"smithing_progression:flint_pickaxe_head", "primity:flint_pickaxe", "other:copper_hoe"})
	void ignoresOtherItems(String id) {
		assertNull(EarlyGear.ITEMS.get(id));
	}
}
