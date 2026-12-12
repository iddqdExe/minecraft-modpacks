package mekanism.port.tests;

import mekanism.common.tile.machine.TileEntityChemicalCrystallizer;
import mekanism.common.tile.machine.TileEntityChemicalDissolutionChamber;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalOxidizer;
import mekanism.common.tile.machine.TileEntityChemicalWasher;
import mekanism.common.tile.machine.TileEntityCrusher;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityRotaryCondensentrator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.common.tile.component.config.DataType.INPUT_1;
import static mekanism.common.tile.component.config.DataType.INPUT_2;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static mekanism.common.tile.component.config.DataType.OUTPUT_2;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

final class DeepSlurryLine extends DeepLine {
    private static final BlockPos DISSOLVE = INJECT.west(3);
    private static final BlockPos WASH = DISSOLVE.east();
    private final TileEntityChemicalDissolutionChamber chamber;
    private final TileEntityChemicalWasher washer;
    final TileEntityChemicalCrystallizer crystallizer;

    DeepSlurryLine(GameTestHelper test) {
        super(test);
        chamber = machine(DISSOLVE, CHEMICAL_DISSOLUTION_CHAMBER.value(), TileEntityChemicalDissolutionChamber.class);
        side(chamber, ITEM, UP, INPUT);
        side(chamber, CHEMICAL, SOUTH, INPUT);
        washer = machine(WASH, CHEMICAL_WASHER.value(), TileEntityChemicalWasher.class);
        side(washer, FLUID, UP, INPUT);
        side(washer, CHEMICAL, WEST, INPUT);
        crystallizer = machine(INJECT.west(), CHEMICAL_CRYSTALLIZER.value(), TileEntityChemicalCrystallizer.class);
        side(crystallizer, CHEMICAL, WEST, INPUT);
    }

    void continuousDissolution() {
        eject(chamber, CHEMICAL, EAST, OUTPUT);
        eject(washer, CHEMICAL, EAST, OUTPUT);
        eject(crystallizer, ITEM, EAST, OUTPUT);
        continuous(5, () -> {
            produceAcid(null);
            water(WASH, 5_000);
            supply(DISSOLVE, UP, Items.DEEPSLATE_IRON_ORE, 1);
        });
    }

    private void produceAcid(@Nullable GameTestSequence sequence) {
        BlockPos mix = DISSOLVE.south(2);
        var crusher = machine(mix.west(2), CRUSHER.value(), TileEntityCrusher.class);
        side(crusher, ITEM, UP, INPUT);
        var oxidizer = machine(mix.west(), CHEMICAL_OXIDIZER.value(), TileEntityChemicalOxidizer.class);
        side(oxidizer, ITEM, WEST, INPUT);
        var oxygen = machine(mix.east(), ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(oxygen, FLUID, UP, INPUT);
        var trioxide = machine(mix, CHEMICAL_INFUSER.value(), TileEntityChemicalInfuser.class);
        side(trioxide, CHEMICAL, EAST, INPUT_1);
        side(trioxide, CHEMICAL, WEST, INPUT_2);
        var rotary = machine(mix.north().east(), ROTARY_CONDENSENTRATOR.value(), TileEntityRotaryCondensentrator.class);
        if (!rotary.getMode()) rotary.nextMode();
        side(rotary, FLUID, UP, INPUT);
        var acid = machine(mix.north(), CHEMICAL_INFUSER.value(), TileEntityChemicalInfuser.class);
        side(acid, CHEMICAL, SOUTH, INPUT_1);
        side(acid, CHEMICAL, EAST, INPUT_2);

        supply(mix.west(2), UP, Items.SULFUR, 1);
        water(mix.east(), 400);
        water(mix.north().east(), 400);
        if (sequence == null) {
            eject(crusher, ITEM, EAST, OUTPUT);
            eject(oxidizer, CHEMICAL, EAST, OUTPUT);
            eject(oxygen, CHEMICAL, WEST, OUTPUT_2);
            eject(trioxide, CHEMICAL, NORTH, OUTPUT);
            eject(rotary, CHEMICAL, WEST, OUTPUT);
            eject(acid, CHEMICAL, NORTH, OUTPUT);
            return;
        }
        release(sequence, crusher, "dust_sulfur", 4);
        sequence.thenWaitUntil(() -> {
            gas(oxidizer.gasTank, "sulfur_dioxide", 400);
            gas(oxygen.rightTank, "oxygen", 200);
            gas(rotary.gasTank, "water_vapor", 400);
        }).thenExecute(() -> {
            empty(crusher);
            empty(oxidizer);
            gas(oxygen.leftTank, "hydrogen", 400);
            test.assertTrue(oxygen.fluidTank.isEmpty() && rotary.fluidTank.isEmpty(), "Остаток воды до синтеза");
            eject(oxidizer, CHEMICAL, EAST, OUTPUT);
            eject(oxygen, CHEMICAL, WEST, OUTPUT_2);
        }).thenWaitUntil(() -> gas(trioxide.centerTank, "sulfur_trioxide", 400))
          .thenExecute(() -> {
              test.assertTrue(oxidizer.gasTank.isEmpty() && oxygen.rightTank.isEmpty()
                      && trioxide.leftTank.isEmpty() && trioxide.rightTank.isEmpty(), "Расход SO₂ и O₂");
              eject(trioxide, CHEMICAL, NORTH, OUTPUT);
              eject(rotary, CHEMICAL, WEST, OUTPUT);
          }).thenWaitUntil(() -> gas(acid.centerTank, "sulfuric_acid", 400))
          .thenExecute(() -> {
              test.assertTrue(trioxide.centerTank.isEmpty() && rotary.gasTank.isEmpty()
                      && acid.leftTank.isEmpty() && acid.rightTank.isEmpty(), "Расход SO₃ и пара");
              eject(acid, CHEMICAL, NORTH, OUTPUT);
          });
    }

    GameTestSequence wash(Item ore, int count, int slurry, int waterMb) {
        supply(DISSOLVE, UP, ore, count);
        var sequence = prepare();
        sequence.thenExecute(() -> {
            test.assertTrue(chamber.injectTank.isEmpty() && chamber.outputTank.isEmpty(), "Растворение без кислоты");
            test.assertValueEqual(chamber.getRecipeProgress(), 0, "Прогресс без кислоты");
            batch(chamber, ore, count);
        });
        produceAcid(sequence);
        sequence.thenWaitUntil(() -> gas(chamber.outputTank, "dirty_iron", slurry))
                .thenExecute(() -> {
                    empty(chamber);
                    test.assertTrue(chamber.injectTank.amountAsLong() > 0 && chamber.injectTank.amountAsLong() < 400, "Расход кислоты");
                    test.assertValueEqual(chamber.injectTank.resource(), chemical(test, "sulfuric_acid"), "Остаток кислоты");
                    eject(chamber, CHEMICAL, EAST, OUTPUT);
                }).thenWaitUntil(() -> gas(washer.inputTank, "dirty_iron", slurry))
                .thenExecute(() -> water(WASH, 4))
                .thenExecuteAfter(20, () -> {
                    gas(washer.inputTank, "dirty_iron", slurry);
                    test.assertTrue(washer.outputTank.isEmpty(), "Промывка при нехватке воды");
                    test.assertValueEqual(washer.fluidTank.amountAsLong(), 4L, "Потеря воды");
                    water(WASH, 1);
                }).thenWaitUntil(() -> gas(washer.outputTank, "clean_iron", 1))
                .thenExecute(() -> {
                    gas(washer.inputTank, "dirty_iron", slurry - 1);
                    test.assertTrue(washer.fluidTank.isEmpty(), "Расход 5 mB на единицу");
                });
        // Бак вмещает 10 000 mB. Следующая порция поступает только после опустошения.
        for (int left = waterMb - 5; left > 0; left -= 10_000) {
            int portion = Math.min(left, 10_000);
            sequence.thenExecute(() -> water(WASH, portion))
                    .thenWaitUntil(() -> test.assertTrue(washer.fluidTank.isEmpty(), "Расход порции " + portion));
        }
        return sequence.thenExecute(() -> {
            test.assertTrue(chamber.outputTank.isEmpty() && washer.inputTank.isEmpty(), "Остаток грязной суспензии");
            gas(washer.outputTank, "clean_iron", slurry);
            eject(washer, CHEMICAL, EAST, OUTPUT);
        }).thenWaitUntil(() -> gas(crystallizer.inputTank, "clean_iron", slurry));
    }

    void dissolve(Item ore, int count, int slurry, int waterMb, int crystals) {
        var sequence = wash(ore, count, slurry, waterMb);
        sequence.thenWaitUntil(() -> batch(crystallizer, item("crystal_iron"), 1))
                .thenExecute(() -> gas(crystallizer.inputTank, "clean_iron", slurry - 200));
        release(sequence, crystallizer, "crystal_iron", crystals);
        sequence.thenExecute(() -> {
            test.assertTrue(washer.outputTank.isEmpty() && crystallizer.inputTank.isEmpty(), "Остаток чистой суспензии");
            System.out.println("Deep " + count + " " + ore + " -> dirty=clean=" + slurry + " water=" + waterMb + " crystals=" + crystals);
        });
        finish(sequence, item("crystal_iron"), crystals, crystals);
    }
}
