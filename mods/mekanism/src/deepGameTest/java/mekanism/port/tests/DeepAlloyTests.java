package mekanism.port.tests;

import java.util.List;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;

import static mekanism.common.lib.transmitter.TransmissionType.ITEM;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.*;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class DeepAlloyTests {
    @GameTest(structure = ROOM, maxTicks = 4_000)
    public void bothCircuitRoutes(GameTestHelper test) {
        new Workshop(test).start();
    }

    private static final class Workshop extends DeepRig {
        Workshop(GameTestHelper test) {
            super(test);
        }

        private TileEntityConfigurableMachine processor(BlockPos pos, Block block) {
            var tile = machine(pos, block, TileEntityConfigurableMachine.class);
            side(tile, ITEM, UP, INPUT);
            side(tile, ITEM, EAST, OUTPUT);
            if (tile instanceof TileEntityMetallurgicInfuser) side(tile, ITEM, NORTH, EXTRA);
            return tile;
        }

        private TileEntityMetallurgicInfuser infuser(BlockPos pos) {
            return (TileEntityMetallurgicInfuser) processor(pos, METALLURGIC_INFUSER.value());
        }

        private Storage<ItemVariant> items(TileEntityConfigurableMachine tile, Direction side) {
            return ItemStorage.SIDED.find(test.getLevel(), tile.getBlockPos(), side);
        }

        // Разделяем реальные партии между несколькими получателями, в том числе по слотам инфузии.
        private void transfer(TileEntityConfigurableMachine source, String name, int count,
                              TileEntityConfigurableMachine destination, Direction side) {
            var variant = ItemVariant.of(item(name));
            try (var tx = Transaction.openOuter()) {
                test.assertValueEqual(items(source, EAST).extract(variant, count, tx), (long) count, "Извлечение " + name);
                test.assertValueEqual(items(destination, side).insert(variant, count, tx), (long) count, "Приём " + name);
                tx.commit();
            }
        }

        private ItemStack take(TileEntityConfigurableMachine source, String name, int count) {
            var variant = ItemVariant.of(item(name));
            try (var tx = Transaction.openOuter()) {
                test.assertValueEqual(items(source, EAST).extract(variant, count, tx), (long) count, "Для верстака " + name);
                tx.commit();
            }
            return variant.toStack(count);
        }

        private ItemStack craft(ItemStack circuit, ItemStack alloys, String result) {
            var level = test.getLevel();
            var grid = CraftingInput.of(3, 1, List.of(alloys.split(1), circuit, alloys));
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level);
            test.assertTrue(recipe.isPresent(), "Рецепт на верстаке для " + result);
            var upgraded = recipe.orElseThrow().value().assemble(grid);
            test.assertTrue(ItemStack.matches(upgraded, new ItemStack(item(result))), "Выход верстака " + result);
            return upgraded;
        }

        void start() {
            var diamond = processor(A, ENRICHMENT_CHAMBER.value());
            var dust = processor(A.east(2), CRUSHER.value());
            var refined = infuser(A.east(4));
            var enriched = processor(A.east(6), ENRICHMENT_CHAMBER.value());
            var infused = infuser(A.south(2));
            var reinforced = infuser(A.south(2).east(2));
            var atomic = infuser(A.south(2).east(4));
            var basic = infuser(A.south(4));
            var advanced = infuser(A.south(4).east(2));
            var elite = infuser(A.south(4).east(4));
            var ultimate = infuser(A.south(4).east(6));
            supply(A, UP, Items.DIAMOND, 4);
            supply(A.east(2), UP, Items.OBSIDIAN, 1);
            supply(A.south(2), UP, Items.COPPER_INGOT, 6);
            supply(A.south(2), NORTH, Items.REDSTONE, 6);
            supply(A.south(4), UP, item("ingot_osmium"), 2);
            supply(A.south(4), NORTH, Items.REDSTONE, 4);
            supply(A.south(4).east(2), NORTH, Items.REDSTONE, 6);

            test.startSequence().thenWaitUntil(() -> {
                batch(diamond, item("enriched_diamond"), 4);
                batch(dust, item("dust_obsidian"), 4);
                batch(infused, item("alloy_infused"), 6);
                batch(basic, item("basic_control_circuit"), 2);
            }).thenExecute(() -> {
                test.assertTrue(infused.infusionTank.isEmpty() && basic.infusionTank.isEmpty(), "Расход 60 и 40 редстоуна");
                gas(advanced.infusionTank, "redstone", 60);
                transfer(diamond, "enriched_diamond", 1, refined, NORTH);
                transfer(diamond, "enriched_diamond", 1, reinforced, NORTH);
                transfer(diamond, "enriched_diamond", 2, elite, NORTH);
                transfer(dust, "dust_obsidian", 4, refined, UP);
                transfer(infused, "alloy_infused", 4, reinforced, UP);
                transfer(basic, "basic_control_circuit", 1, advanced, UP);
            }).thenWaitUntil(() -> {
                batch(refined, item("dust_refined_obsidian"), 4);
                batch(reinforced, item("alloy_reinforced"), 4);
                batch(advanced, item("advanced_control_circuit"), 1);
            }).thenExecute(() -> {
                gas(refined.infusionTank, "diamond", 40);
                gas(elite.infusionTank, "diamond", 160);
                test.assertTrue(reinforced.infusionTank.isEmpty() && advanced.infusionTank.isEmpty(), "Расход 80 алмаза и 60 редстоуна");
                transfer(refined, "dust_refined_obsidian", 4, enriched, UP);
                transfer(advanced, "advanced_control_circuit", 1, elite, UP);
            }).thenWaitUntil(() -> {
                batch(enriched, item("enriched_refined_obsidian"), 4);
                batch(elite, item("elite_control_circuit"), 1);
            }).thenExecute(() -> {
                gas(elite.infusionTank, "diamond", 40);
                transfer(enriched, "enriched_refined_obsidian", 1, atomic, NORTH);
                transfer(enriched, "enriched_refined_obsidian", 3, ultimate, NORTH);
            }).thenWaitUntil(() -> {
                gas(atomic.infusionTank, "refined_obsidian", 80);
                gas(ultimate.infusionTank, "refined_obsidian", 240);
            }).thenExecute(() -> {
                transfer(reinforced, "alloy_reinforced", 2, atomic, UP);
                transfer(elite, "elite_control_circuit", 1, ultimate, UP);
            }).thenWaitUntil(() -> {
                batch(atomic, item("alloy_atomic"), 2);
                batch(ultimate, item("ultimate_control_circuit"), 1);
            }).thenExecute(() -> {
                test.assertTrue(atomic.infusionTank.isEmpty() && ultimate.infusionTank.isEmpty(), "Расход 80 и 240 очищенного обсидиана");
                var first = craft(take(basic, "basic_control_circuit", 1), take(infused, "alloy_infused", 2), "advanced_control_circuit");
                var second = craft(first, take(reinforced, "alloy_reinforced", 2), "elite_control_circuit");
                var third = craft(second, take(atomic, "alloy_atomic", 2), "ultimate_control_circuit");
                test.assertTrue(ItemStack.matches(third, take(ultimate, "ultimate_control_circuit", 1)), "Различие двух путей");
                for (var tile : List.of(diamond, dust, refined, enriched, infused, reinforced, atomic, basic, advanced, elite, ultimate)) {
                    empty(tile);
                }
            }).thenSucceed();
        }
    }
}
