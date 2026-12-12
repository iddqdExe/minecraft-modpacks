package mekanism.port.tests;

import mekanism.api.upgrade.UpgradeIds;
import mekanism.common.tile.machine.TileEntityChemicalDissolutionChamber;
import mekanism.common.tile.machine.TileEntityChemicalInjectionChamber;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;

import static mekanism.common.lib.transmitter.TransmissionType.ITEM;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.*;
import static mekanism.port.tests.DeepRig.item;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class DeepShortageTests {
    @GameTest(structure = ROOM, maxTicks = 2_500)
    public void exhaustBothReagents(GameTestHelper test) {
        var rig = new DeepRig(test);
        var salt = rig.machine(A, ENRICHMENT_CHAMBER.value(), TileEntityConfigurableMachine.class);
        var sulfur = rig.machine(A.south(2), CRUSHER.value(), TileEntityConfigurableMachine.class);
        var injector = rig.machine(A.east(), CHEMICAL_INJECTION_CHAMBER.value(), TileEntityChemicalInjectionChamber.class);
        var chamber = rig.machine(A.south(2).east(), CHEMICAL_DISSOLUTION_CHAMBER.value(), TileEntityChemicalDissolutionChamber.class);
        for (var source : new TileEntityConfigurableMachine[]{salt, sulfur}) {
            side(source, ITEM, UP, INPUT);
            rig.upgrade(source, UpgradeIds.SPEED);
            eject(source, ITEM, EAST, OUTPUT);
        }
        for (var target : new TileEntityConfigurableMachine[]{injector, chamber}) {
            side(target, ITEM, UP, INPUT);
            side(target, ITEM, WEST, EXTRA);
        }
        rig.supply(A, UP, item("block_salt"), 1);
        rig.supply(A.south(2), UP, Items.SULFUR, 1);
        test.startSequence().thenWaitUntil(() -> {
            // Один блок даёт четыре порции по две единицы при прямом преобразовании в слоте.
            rig.gas(injector.chemicalTank, "hydrogen_chloride", 8);
            rig.gas(chamber.injectTank, "sulfuric_acid", 8);
        }).thenExecute(() -> {
            rig.supply(A.east(), UP, Items.IRON_ORE, 1);
            rig.supply(A.south(2).east(), UP, Items.IRON_ORE, 1);
        }).thenWaitUntil(() -> test.assertTrue(injector.chemicalTank.isEmpty() && chamber.injectTank.isEmpty(), "Газ не закончился"))
          .thenExecute(() -> {
              // Химикаты расходуются случайно. Сверяем фактическую точку остановки, не задавая тик извне.
              int injection = injector.getRecipeProgress();
              int dissolution = chamber.getRecipeProgress();
              test.assertTrue(injection > 0 && injection < 200 && dissolution > 0 && dissolution < 100, "Нет незавершённых операций");
              test.startSequence().thenExecuteAfter(220, () -> {
                  test.assertValueEqual(injector.getRecipeProgress(), injection, "Прогресс без HCl");
                  test.assertValueEqual(chamber.getRecipeProgress(), dissolution, "Прогресс без кислоты");
                  rig.batch(injector, Items.IRON_ORE, 1);
                  rig.batch(chamber, Items.IRON_ORE, 1);
                  rig.batch(injector, item("shard_iron"), 0);
                  test.assertTrue(chamber.outputTank.isEmpty(), "Суспензия до возобновления");
                  rig.supply(A, UP, item("block_salt"), 64);
                  rig.supply(A.south(2), UP, Items.SULFUR, 64);
              }).thenWaitUntil(() -> {
                  rig.batch(injector, item("shard_iron"), 4);
                  rig.gas(chamber.outputTank, "dirty_iron", 1_000);
              }).thenExecuteAfter(220, () -> {
                  rig.batch(injector, Items.IRON_ORE, 0);
                  rig.batch(chamber, Items.IRON_ORE, 0);
                  rig.batch(injector, item("shard_iron"), 4);
                  rig.gas(chamber.outputTank, "dirty_iron", 1_000);
                  System.out.println("Deep pause HCl=" + injection + "/200 acid=" + dissolution + "/100");
              }).thenSucceed();
          });
    }
}
