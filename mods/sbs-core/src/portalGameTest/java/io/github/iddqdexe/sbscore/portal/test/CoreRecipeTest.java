package io.github.iddqdexe.sbscore.portal.test;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.ItemStackToChemicalRecipe;
import mekanism.api.recipes.ItemStackToEnergyRecipe;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.vanilla_input.SingleItemChemicalRecipeInput;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.List;

import static io.github.iddqdexe.sbscore.portal.test.PortalFixture.stack;

// Проверяем раскладки, теги и результаты загруженных рецептов. Повторяемые операции показаны по одному разу.
public class CoreRecipeTest {
	@GameTest
	public void beforeEnd(GameTestHelper h) {
		var iron = new ItemStack(Items.IRON_INGOT);
		var red = new ItemStack(Items.REDSTONE);
		var furnace = new ItemStack(Items.FURNACE);
		var osmium = smelt(h, stack("mekanism:raw_osmium", 1));
		craft(h, "metallurgic_infuser", iron, furnace, iron, red, osmium, red, iron, furnace, iron);
		var energy = (ItemStackToEnergyRecipe) recipe(h, "energy_conversion/redstone");
		h.assertTrue(energy.matches(new SingleRecipeInput(red), h.getLevel()) && energy.getOutput(red) > 0, "Питание редстоуном");
		var carbon = convert(h, "carbon/from_coal", new ItemStack(Items.COAL));
		var enriched = infuse(h, "processing/iron/enriched", iron, carbon);
		var steel = smelt(h, infuse(h, "processing/steel/enriched_iron_to_dust", enriched, carbon));
		var glass = new ItemStack(Items.GLASS);
		var casing = craft(h, "steel_casing", steel, glass, steel, glass, osmium, glass, steel, glass, steel);
		var redstone = convert(h, "redstone/from_dust", red);
		var circuit = infuse(h, "control_circuit/basic", osmium, redstone.copyWithAmount(2 * redstone.amount()));
		var lava = new ItemStack(Items.LAVA_BUCKET);
		craft(h, "crusher", red, circuit, red, lava, casing, lava, red, circuit, red);

		var infused = infuse(h, "metallurgic_infusing/alloy/infused", new ItemStack(Items.COPPER_INGOT), redstone);
		var dust = convert(h, "diamond/from_dust", stack("sbs_core:diamond_dust", 1));
		var reinforced = infuse(h, "metallurgic_infusing/alloy/reinforced", infused, dust.copyWithAmount(2 * dust.amount()));
		var crush = (ItemStackToItemStackRecipe<?, ?>) recipe(h, "crushing/obsidian_to_dust");
		var obsidian = crush.assemble(new SingleRecipeInput(new ItemStack(Items.OBSIDIAN)));
		h.assertTrue(obsidian.getCount() == 4, "Выход обсидиановой пыли");
		var refined = infuse(h, "processing/refined_obsidian/dust/from_obsidian_dust", obsidian.copyWithCount(1), dust);
		var reagent = convert(h, "refined_obsidian/from_dust", refined);
		var atomic = infuse(h, "metallurgic_infusing/alloy/atomic", reinforced, reagent.copyWithAmount(4 * reagent.amount()));
		var pearl = new ItemStack(Items.ENDER_PEARL);
		var gold = new ItemStack(Items.GOLD_INGOT);
		var core = craft(h, "teleportation_core", pearl, atomic, pearl, gold, new ItemStack(Items.DIAMOND), gold, pearl, atomic, pearl);
		var f = new PortalFixture(h);
		new TechScores(f.player).prepare(1, 1);
		f.frame();
		f.use(core);
		h.assertTrue(f.open() && core.isEmpty(), "Ядро с верстака не открыло портал");
		h.succeed();
	}

	private static Recipe<?> recipe(GameTestHelper h, String id) {
		var key = ResourceKey.create(Registries.RECIPE, Identifier.parse("mekanism:" + id));
		return h.getLevel().recipeAccess().byKey(key).orElseThrow().value();
	}

	private static ItemStack smelt(GameTestHelper h, ItemStack item) {
		var input = new SingleRecipeInput(item);
		var level = h.getLevel();
		return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).orElseThrow().value().assemble(input);
	}

	private static ItemStack craft(GameTestHelper h, String id, ItemStack... items) {
		var input = CraftingInput.of(3, 3, List.of(items));
		var level = h.getLevel();
		var found = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
		h.assertTrue(found.isPresent(), "Не работает раскладка " + id);
		var output = found.orElseThrow().value().assemble(input);
		h.assertTrue(ItemStack.matches(output, stack("mekanism:" + id, 1)), "Результат " + id);
		return output;
	}

	private static ChemicalStack convert(GameTestHelper h, String id, ItemStack item) {
		var recipe = (ItemStackToChemicalRecipe<?, ?>) recipe(h, "chemical_conversion/" + id);
		h.assertTrue(recipe.matches(new SingleRecipeInput(item), h.getLevel()), "Реагент " + id);
		return recipe.getOutput(item).create();
	}

	private static ItemStack infuse(GameTestHelper h, String id, ItemStack item, ChemicalStack reagent) {
		var recipe = (ItemStackChemicalToItemStackRecipe<?, ?>) recipe(h, id);
		var input = new SingleItemChemicalRecipeInput(item, reagent);
		h.assertTrue(recipe.matches(input, h.getLevel()), "Инфузор " + id);
		return recipe.assemble(input);
	}
}
