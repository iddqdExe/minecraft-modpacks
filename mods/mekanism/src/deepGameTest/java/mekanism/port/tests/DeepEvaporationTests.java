package mekanism.port.tests;

import mekanism.common.registries.MekanismFluids;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.port.tests.DeepTower.*;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class DeepEvaporationTests {
    @GameTest(structure = ROOM, maxTicks = 500)
    public void brineAfterRebuild(GameTestHelper test) {
        test.assertFalse(FabricLoader.getInstance().isModLoaded("mekanismgenerators"), "Загружен Generators");
        var tower = new DeepTower(test);
        var pos = OUT.east(2);
        var separator = place(test, pos, ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(separator, FLUID, WEST, INPUT);
        side(separator, ENERGY, DOWN, INPUT);
        test.startSequence().thenWaitUntil(tower::formed).thenExecute(() -> checkRebuild(test, tower, separator));
    }

    private static void checkRebuild(GameTestHelper test, DeepTower tower, TileEntityElectrolyticSeparator separator) {
        var pos = OUT.east(2);
        double ambient = tower.data().getTemperature();
        tower.water(17);
        var input = fluid(test, IN, NORTH);
        var output = fluid(test, OUT, EAST);
        for (int tick = 1; tick <= 30; tick++) test.runAfterDelay(tick, tower::heat);
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(tower.heater.getTemperature() > ambient + 10, "Нагреватель холодный");
            test.assertTrue(tower.conductor.getTransmitter().getTemperature() > ambient + 10, "Термопровод холодный");
            test.assertTrue(tower.data().getTemperature() > ambient + 10, "Тепло не дошло до башни");
            test.assertValueEqual(tower.data().outputTank.amountAsLong(), 1L, "Из 10 mB воды получается 1 mB рассола");
        }).thenExecute(() -> {
            test.assertValueEqual(tower.data().inputTank.amountAsLong(), 7L, "Остаток воды");
            fill(test, input, FluidVariant.of(Fluids.WATER), 90 * 81L);
        }).thenWaitUntil(() -> contents(test, tower))
          .thenExecute(() -> test.setBlock(WALL, Blocks.AIR))
          .thenWaitUntil(() -> test.assertFalse(tower.data().isFormed(), "После разборки башня работает"))
          .thenExecuteAfter(5, () -> {
              try (var tx = Transaction.openOuter()) {
                  test.assertValueEqual(input.insert(FluidVariant.of(Fluids.WATER), 810, tx), 0L, "Старый вход открыт");
                  test.assertValueEqual(output.extract(FluidVariant.of(MekanismFluids.BRINE.value()), 810, tx), 0L, "Старый выход открыт");
              }
              test.setBlock(WALL, THERMAL_EVAPORATION_BLOCK.value());
          }).thenWaitUntil(tower::formed)
          .thenExecute(() -> {
              contents(test, tower);
              test.assertTrue(tower.data().getTemperature() > ambient + 5, "Потеря тепла при сборке");
              tower.connect();
              charge(test, pos, DOWN, 4);
          }).thenWaitUntil(() -> test.assertFalse(separator.rightTank.isEmpty(), "Нет хлора после повторной сборки"))
          .thenExecuteAfter(10, () -> {
              test.assertTrue(tower.data().outputTank.isEmpty() && separator.fluidTank.isEmpty(), "Остаток рассола");
              test.assertValueEqual(separator.leftTank.resource(), chemical(test, "sodium"), "Натрий");
              test.assertValueEqual(separator.leftTank.amountAsLong(), 1L, "Натрий из 10 mB рассола");
              test.assertValueEqual(separator.rightTank.resource(), chemical(test, "chlorine"), "Хлор");
              test.assertValueEqual(separator.rightTank.amountAsLong(), 1L, "Хлор из 10 mB рассола");
          }).thenSucceed();
    }

    private static void contents(GameTestHelper test, DeepTower tower) {
        test.assertValueEqual(tower.data().outputTank.amountAsLong(), 10L, "Рассол, mB");
        test.assertValueEqual(tower.data().outputTank.resource(), MekanismFluids.BRINE.asResource(), "Вид продукта");
        test.assertValueEqual(tower.data().inputTank.amountAsLong(), 7L, "Вода, mB");
        test.assertValueEqual(tower.data().inputTank.resource().getFluid(), Fluids.WATER, "Вид сырья");
    }
}
