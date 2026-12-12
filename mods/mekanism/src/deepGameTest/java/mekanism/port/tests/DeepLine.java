package mekanism.port.tests;

import mekanism.api.upgrade.UpgradeIds;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalInjectionChamber;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityPurificationChamber;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.common.tile.component.config.DataType.INPUT_1;
import static mekanism.common.tile.component.config.DataType.INPUT_2;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static mekanism.common.tile.component.config.DataType.OUTPUT_1;
import static mekanism.common.tile.component.config.DataType.OUTPUT_2;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

class DeepLine extends DeepRig {
    static final BlockPos INJECT = new BlockPos(7, 2, 6);
    final DeepTower tower;
    private final TileEntityElectrolyticSeparator brine;
    private final TileEntityElectrolyticSeparator water;
    private final TileEntityChemicalInfuser chloride;
    private final TileEntityChemicalInjectionChamber injector;
    private final TileEntityPurificationChamber purifier;
    private final TileEntityConfigurableMachine crusher;
    private final TileEntityConfigurableMachine enricher;
    private final TileEntityConfigurableMachine furnace;
    private final BarrelBlockEntity barrel;

    DeepLine(GameTestHelper test) {
        super(test);
        tower = new DeepTower(test);
        brine = machine(INJECT.north(2), ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(brine, FLUID, WEST, INPUT);
        eject(brine, CHEMICAL, SOUTH, OUTPUT_2);
        water = machine(INJECT.north().east(), ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(water, FLUID, UP, INPUT);
        side(water, CHEMICAL, WEST, OUTPUT_1);
        side(water, CHEMICAL, SOUTH, OUTPUT_2);
        chloride = machine(INJECT.north(), CHEMICAL_INFUSER.value(), TileEntityChemicalInfuser.class);
        side(chloride, CHEMICAL, EAST, INPUT_1);
        side(chloride, CHEMICAL, NORTH, INPUT_2);

        injector = machine(INJECT, CHEMICAL_INJECTION_CHAMBER.value(), TileEntityChemicalInjectionChamber.class);
        purifier = machine(INJECT.east(), PURIFICATION_CHAMBER.value(), TileEntityPurificationChamber.class);
        for (var chamber : new TileEntityConfigurableMachine[]{injector, purifier}) {
            side(chamber, CHEMICAL, NORTH, INPUT);
            side(chamber, ITEM, WEST, INPUT);
            upgrade(chamber, UpgradeIds.CHEMICAL);
        }
        crusher = processing(2, CRUSHER.value());
        enricher = processing(3, ENRICHMENT_CHAMBER.value());
        furnace = processing(4, ENERGIZED_SMELTER.value());
        test.setBlock(INJECT.east(5), Blocks.BARREL);
        barrel = test.getBlockEntity(INJECT.east(5), BarrelBlockEntity.class);
    }

    private TileEntityConfigurableMachine processing(int offset, Block block) {
        var tile = machine(INJECT.east(offset), block, TileEntityConfigurableMachine.class);
        side(tile, ITEM, WEST, INPUT);
        upgrade(tile, UpgradeIds.SPEED);
        return tile;
    }

    void inject(Item ore, int count, int ingots) {
        supply(INJECT, WEST, ore, count);
        finish(prepare(), ore, count, ingots);
    }

    // При непрерывной работе все выходы открыты до подачи сырья. Тест только наблюдает за бочкой.
    void continuousInjection() {
        continuous(4, () -> supply(INJECT, WEST, Items.DEEPSLATE_IRON_ORE, 1));
    }

    void continuous(int ingots, Runnable start) {
        water.getConfig().getConfig(CHEMICAL).setEjecting(true);
        eject(chloride, CHEMICAL, SOUTH, OUTPUT);
        for (var tile : new TileEntityConfigurableMachine[]{injector, purifier, crusher, enricher, furnace}) {
            eject(tile, ITEM, EAST, OUTPUT);
        }
        test.startSequence().thenWaitUntil(tower::formed).thenExecute(() -> {
            startTower();
            water(INJECT.north().east(), 2_000);
            start.run();
        }).thenWaitUntil(() -> test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), ingots, "Непрерывная линия"))
          .thenExecuteAfter(250, () -> {
              empty(injector);
              empty(purifier);
              empty(crusher);
              empty(enricher);
              empty(furnace);
              test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), ingots, "Лишние слитки");
              gas(brine.leftTank, "sodium", 1_000);
              System.out.println("Deep continuous deepslate -> " + ingots + " iron, ticks=" + test.getTick());
          }).thenSucceed();
    }

    private void startTower() {
        tower.water(100_000);
        tower.connect();
        for (int tick = 1; tick <= 250; tick++) test.runAfterDelay(tick, tower::heat);
    }

    GameTestSequence prepare() {
        return test.startSequence().thenWaitUntil(tower::formed).thenExecute(() -> {
            startTower();
            water(INJECT.north().east(), 2);
        }).thenWaitUntil(() -> {
            gas(water.leftTank, "hydrogen", 2);
            gas(water.rightTank, "oxygen", 1);
            test.assertTrue(water.fluidTank.isEmpty(), "Расход 2 mB воды");
        }).thenExecute(() -> {
            water(INJECT.north().east(), 1_998);
            water.getConfig().getConfig(CHEMICAL).setEjecting(true);
        }).thenWaitUntil(() -> {
            gas(brine.leftTank, "sodium", 1_000);
            gas(chloride.centerTank, "hydrogen_chloride", 1_000);
        }).thenExecute(() -> {
            test.assertTrue(tower.data().inputTank.isEmpty() && tower.data().outputTank.isEmpty()
                    && brine.fluidTank.isEmpty() && brine.rightTank.isEmpty(), "Остатки электролиза рассола");
            test.assertTrue(chloride.rightTank.isEmpty() && water.fluidTank.isEmpty(), "Остатки хлора или воды");
            gas(chloride.leftTank, "hydrogen", 1_000);
            test.assertValueEqual(water.rightTank.amountAsLong() + purifier.chemicalTank.amountAsLong(), 1_000L, "Кислород");
            test.assertValueEqual(purifier.chemicalTank.resource(), chemical(test, "oxygen"), "Кислород в камере");
        });
    }

    // Перед включением штатного автовыброса сверяем всю партию в выходном слоте.
    // Дальше её забирает соседняя машина без переноса предметов кодом теста.
    void finish(GameTestSequence sequence, Item input, int count, int ingots) {
        sequence.thenExecuteAfter(210, () -> {
            batch(injector, input, count);
            test.assertTrue(injector.chemicalTank.isEmpty() && !injector.energyContainer().isEmpty(), "Пауза без HCl");
            test.assertValueEqual(injector.getRecipeProgress(), 0, "Работа без реагента");
            batch(injector, item("shard_iron"), 0);
            eject(chloride, CHEMICAL, SOUTH, OUTPUT);
        });
        release(sequence, injector, "shard_iron", ingots);
        release(sequence, purifier, "clump_iron", ingots);
        release(sequence, crusher, "dirty_dust_iron", ingots);
        release(sequence, enricher, "dust_iron", ingots);
        sequence.thenExecute(() -> eject(furnace, ITEM, EAST, OUTPUT))
                .thenWaitUntil(() -> test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), ingots, "Слитки в бочке"))
                .thenExecuteAfter(30, () -> {
                    empty(injector);
                    empty(purifier);
                    empty(crusher);
                    empty(enricher);
                    empty(furnace);
                    test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), ingots, "Повторная выдача");
                    long hcl = chloride.centerTank.amountAsLong() + injector.chemicalTank.amountAsLong();
                    long oxygen = water.rightTank.amountAsLong() + purifier.chemicalTank.amountAsLong();
                    test.assertTrue(hcl > 0 && hcl < 1_000 && oxygen > 0 && oxygen < 1_000, "Расход HCl и кислорода");
                    System.out.println("Deep " + count + " " + input + " -> " + ingots + " iron, HCl=" + hcl + " O2=" + oxygen
                            + " ticks=" + test.getTick());
                }).thenSucceed();
    }

    void release(GameTestSequence sequence, TileEntityConfigurableMachine tile, String name, int count) {
        var product = item(name);
        sequence.thenWaitUntil(() -> batch(tile, product, count)).thenExecute(() -> eject(tile, ITEM, EAST, OUTPUT));
    }
}
