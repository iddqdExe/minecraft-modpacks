package rearth.oritech.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import rearth.oritech.Oritech;
import rearth.oritech.block.entity.augmenter.api.CustomAugmentsCollection;
import rearth.oritech.init.BlockContent;
import rearth.oritech.init.ItemContent;
import rearth.oritech.init.datapack.AugmentContent;
import rearth.oritech.init.recipes.RecipeContent;

import java.util.ArrayList;
import java.util.List;

/**
 * Данные Oritech, переведённые на формат 26.3, читаются сервером: рецепты всех типов, таблицы лута
 * (condition/modifier, match_block), достижения (recipes, условия игрока), аугменты, фичи мира, компост.
 */
public class OritechDataGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @GameTest
    public void recipesOfEveryMachineTypeAreLoaded(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
        var empty = new ArrayList<String>();
        for (var type : List.of(RecipeContent.PULVERIZER, RecipeContent.FRAGMENT_FORGE, RecipeContent.ASSEMBLER,
                RecipeContent.REFINERY, RecipeContent.FOUNDRY, RecipeContent.CENTRIFUGE, RecipeContent.CENTRIFUGE_FLUID,
                RecipeContent.ATOMIC_FORGE, RecipeContent.BIO_GENERATOR, RecipeContent.FUEL_GENERATOR,
                RecipeContent.LAVA_GENERATOR, RecipeContent.STEAM_ENGINE, RecipeContent.BEDROCK_EXTRACTOR,
                RecipeContent.PARTICLE_COLLISION, RecipeContent.INDUSTRIAL_CHILLER, RecipeContent.REACTOR, RecipeContent.LASER)) {
            var recipeType = type.get();
            if (recipes.stream().noneMatch(holder -> holder.value().getType() == recipeType)) {
                empty.add(recipeType.toString());
            }
        }
        helper.assertTrue(empty.isEmpty(), "recipe types without recipes: " + empty);
        helper.succeed();
    }

    @GameTest
    public void blockLootTablesUseNewFormat(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(POS);

        var frame = Block.getDrops(BlockContent.MACHINE_FRAME.get().defaultBlockState(), level, pos, null);
        helper.assertTrue(countOf(frame, BlockContent.MACHINE_FRAME.get().asItem().getDefaultInstance()) == 1, "machine frame drops itself: " + frame);

        // без инструмента: ветка match_tool (шёлк) не срабатывает, apply_bonus ore_drops даёт сырой никель
        var ore = Block.getDrops(BlockContent.NICKEL_ORE.get().defaultBlockState(), level, pos, null);
        helper.assertTrue(countOf(ore, ItemContent.RAW_NICKEL.get().getDefaultInstance()) >= 1, "nickel ore drops raw nickel: " + ore);

        // block_state_property → match_block: двойная плита даёт две
        var slab = BlockContent.CARBON_PLATING_SLAB.get();
        var doubleSlab = Block.getDrops(slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), level, pos, null);
        helper.assertTrue(countOf(doubleSlab, slab.asItem().getDefaultInstance()) == 2, "double slab drops two: " + doubleSlab);
        var singleSlab = Block.getDrops(slab.defaultBlockState(), level, pos, null);
        helper.assertTrue(countOf(singleSlab, slab.asItem().getDefaultInstance()) == 1, "single slab drops one: " + singleSlab);
        helper.succeed();
    }

    @GameTest
    public void advancementsAreLoaded(GameTestHelper helper) {
        var advancements = helper.getLevel().getServer().getAdvancements();
        // recipe_unlocked: recipe → recipes
        helper.assertTrue(advancements.get(Oritech.id("recipes/misc/accelerator_ring")) != null, "recipe advancement loaded");
        // условия игрока одним условием, stepping_on → minecraft:stepping_on
        helper.assertTrue(advancements.get(Identifier.withDefaultNamespace("oritech/resource_node")) != null, "resource node advancement loaded");
        helper.succeed();
    }

    @GameTest
    public void augmentsAreLoaded(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(AugmentContent.AUGMENT_REGISTRY_KEY);
        var flightKey = ResourceKey.create(AugmentContent.AUGMENT_REGISTRY_KEY, Oritech.id("augment/flight"));
        helper.assertTrue(registry.get(flightKey).isPresent(), "flight augment data loaded");
        helper.assertTrue(registry.listElements().count() >= 20, "augment registry has entries: " + registry.listElements().count());
        // полёт — свой custom-аугмент порта вместо атрибута neoforge:creative_flight
        helper.assertTrue(CustomAugmentsCollection.getById(Oritech.id("augment/flight")) != null, "flight custom augment registered");
        helper.succeed();
    }

    @GameTest
    public void worldgenFeaturesAreLoaded(GameTestHelper helper) {
        var placed = helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        for (var name : List.of("ore_nickel", "ore_platinum", "oil_spring", "resource_node_common", "uranium_patch")) {
            helper.assertTrue(placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Oritech.id(name))).isPresent(), "placed feature " + name);
        }
        helper.succeed();
    }

    @GameTest
    public void biomassIsCompostable(GameTestHelper helper) {
        for (var item : List.of(ItemContent.BIOMASS.get(), ItemContent.BANANA.get(), ItemContent.PACKED_WHEAT.get(), BlockContent.BIOMASS.get().asItem())) {
            helper.assertTrue(item.components().has(DataComponents.COMPOSTABLE), "compostable: " + item);
        }
        helper.succeed();
    }

    private static int countOf(List<ItemStack> stacks, ItemStack item) {
        return stacks.stream().filter(stack -> ItemStack.isSameItem(stack, item)).mapToInt(ItemStack::getCount).sum();
    }
}
