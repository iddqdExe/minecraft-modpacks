package io.github.iddqdexe.sbscore.reactors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tier;
import owmii.powah.block.reactor.ReactorBlock;
import owmii.powah.block.reactor.ReactorBlockEntity;
import owmii.powah.item.Itms;
import owmii.powah.lib.logistics.Redstone;

public class PowahGameTest {
	@GameTest(maxTicks = 400)
	public void generation(GameTestHelper test) {
		if (ReactorChecks.resume(test)) return;
		var pos = new BlockPos(2, 1, 2);
		var block = Blcks.REACTOR.get(Tier.STARTER);
		var state = block.defaultBlockState().setValue(ReactorBlock.CORE, true);
		test.setBlock(pos, state);
		var core = test.getBlockEntity(pos, ReactorBlockEntity.class);
		core.onPlaced(test.getLevel(), state, null, new ItemStack(block, 36));
		test.startSequence()
				.thenWaitUntil(() -> test.assertTrue(core.isBuilt(), "Powah не собрался"))
				.thenExecuteAfter(3, () -> {
					ReactorChecks.unmarked(test, "Собран без топлива");
					core.setRedstoneMode(Redstone.ON);
					core.setStackInSlot(1, new ItemStack(Itms.URANINITE.get()));
				})
				.thenExecuteAfter(4, () -> {
					test.assertFalse(core.isRunning(), "Нет сигнала включения");
					ReactorChecks.unmarked(test, "Остановлен с уранинитом");
					core.getEnergy().setStored(core.getEnergy().getCapacity());
					core.setRedstoneMode(Redstone.IGNORE);
				})
				.thenExecuteAfter(4, () -> {
					test.assertFalse(core.fuel.isEmpty(), "Уранинит не принят");
					ReactorChecks.unmarked(test, "Топливо принято, буфер полон");
					core.getEnergy().setStored(0);
				})
				.thenExecuteAfter(5, () -> {
					test.assertTrue(core.isRunning() && core.getEnergy().getStored() > 0, "Powah не даёт энергию");
					ReactorChecks.marked(test, "Генерация Powah");
					core.setRedstoneMode(Redstone.ON);
				})
				.thenExecuteAfter(4, () -> {
					test.assertFalse(core.isRunning(), "Powah не остановился");
					ReactorChecks.saved(test);
				}).thenSucceed();
	}
}
