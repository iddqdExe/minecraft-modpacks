package io.github.iddqdexe.sbscore.reactors;

import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public class MekanismGameTest {
	@GameTest(maxTicks = 400)
	public void fission(GameTestHelper test) {
		if (ReactorChecks.resume(test)) return;
		ReactorChecks.prepareExistingObjective(test);
		var start = new BlockPos(1, 1, 1);
		for (var pos : BlockPos.betweenClosed(start, start.offset(2, 3, 2))) {
			if (pos.getX() != 2 || pos.getZ() != 2 || pos.getY() == 1 || pos.getY() == 4) {
				test.setBlock(pos, GeneratorsBlocks.FISSION_REACTOR_CASING.get());
			}
		}
		test.setBlock(start.offset(1, 1, 1), GeneratorsBlocks.FISSION_FUEL_ASSEMBLY.get());
		test.setBlock(start.offset(1, 2, 1), GeneratorsBlocks.CONTROL_ROD_ASSEMBLY.get());
		var casing = test.getBlockEntity(start, TileEntityFissionReactorCasing.class);
		test.startSequence()
				.thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Реактор деления не собрался"))
				.thenExecuteAfter(3, () -> {
					ReactorChecks.unmarked(test, "Только собран");
					casing.getMultiblock().setActive(true);
				})
				.thenExecuteAfter(4, () -> {
					var reactor = casing.getMultiblock();
					test.assertTrue(reactor.isActive() && !reactor.isBurning(), "Холостой ход");
					ReactorChecks.unmarked(test, "Включён без топлива");
					reactor.setActive(false);
					try (var tx = Transaction.openRoot()) {
						var fuel = ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ChemicalIds.FISSILE_FUEL));
						test.assertValueEqual(reactor.fuelTank.insert(fuel, 20, tx, AutomationType.EXTERNAL), 20,
								"Загрузка делящегося топлива");
						tx.commit();
					}
				})
				.thenExecuteAfter(4, () -> {
					ReactorChecks.unmarked(test, "Остановлен с топливом");
					casing.getMultiblock().setActive(true);
				})
				.thenExecuteAfter(5, () -> {
					var reactor = casing.getMultiblock();
					test.assertTrue(reactor.isBurning() && reactor.fuelTank.amountAsLong() < 20, "Нет расхода топлива");
					ReactorChecks.marked(test, "Деление Mekanism");
					ReactorChecks.checkNeighbor(test);
					reactor.setActive(false);
				})
				.thenExecuteAfter(4, () -> {
					test.assertFalse(casing.getMultiblock().isBurning(), "Деление не остановилось");
					ReactorChecks.saved(test);
				}).thenSucceed();
	}
}
