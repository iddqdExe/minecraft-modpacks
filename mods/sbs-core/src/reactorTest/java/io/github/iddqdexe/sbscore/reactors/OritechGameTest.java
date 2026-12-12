package io.github.iddqdexe.sbscore.reactors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import rearth.oritech.block.entity.reactor.NuclearReactorControllerBlockEntity;
import rearth.oritech.block.entity.reactor.ReactorFuelPortEntity;
import rearth.oritech.init.BlockContent;
import rearth.oritech.init.ItemContent;

public class OritechGameTest {
	@GameTest(maxTicks = 100)
	public void fuel(GameTestHelper test) {
		if (ReactorChecks.resume(test)) return;
		var center = new BlockPos(2, 2, 2);
		var signal = center.south(2);
		for (var pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
			test.setBlock(pos, BlockContent.REACTOR_WALL.get());
		}
		test.setBlock(center, BlockContent.REACTOR_ROD.get());
		test.setBlock(center.above(), BlockContent.REACTOR_FUEL_PORT.get());
		test.setBlock(center.south(), BlockContent.REACTOR_REDSTONE_PORT.get());
		test.setBlock(center.north(), BlockContent.NUCLEAR_REACTOR_CONTROLLER.get());
		var core = test.getBlockEntity(center.north(), NuclearReactorControllerBlockEntity.class);
		var port = test.getBlockEntity(center.above(), ReactorFuelPortEntity.class);
		core.init(null);
		test.assertTrue(core.active, "Oritech не собрался");
		test.startSequence()
				.thenExecuteAfter(4, () -> {
					ReactorChecks.unmarked(test, "Активный контроллер без топлива");
					core.disabledUntil = test.getLevel().getGameTime() + 100;
					// Даже при аварийной остановке порт расходует внутренний остаток.
					port.availableFuel = 20;
					test.setBlock(signal, Blocks.REDSTONE_BLOCK);
				})
				.thenExecuteAfter(4, () -> {
					test.assertTrue(port.availableFuel < 20 && core.energyStorage.getAmountAsLong() == 0,
							"Ожидался остаточный расход без генерации");
					ReactorChecks.unmarked(test, "Аварийная остановка");
					core.disabledUntil = 0;
				})
				.thenExecuteAfter(4, () -> {
					ReactorChecks.unmarked(test, "Редстоун выключил подачу, в порту остался запас");
					port.availableFuel = 0;
					port.inventory.getStacks().set(0, new ItemStack(ItemContent.URANIUM_PELLET.get()));
					core.energyStorage.set(0);
				})
				.thenExecuteAfter(4, () -> {
					test.assertFalse(port.inventory.isEmpty(), "Редстоун не заблокировал подачу");
					ReactorChecks.unmarked(test, "Остановлен с топливом");
					test.setBlock(signal, Blocks.AIR);
				})
				.thenExecuteAfter(5, () -> {
					test.assertTrue(port.inventory.isEmpty() && port.availableFuel > 0
							&& core.energyStorage.getAmountAsLong() > 0, "Oritech не запустился");
					ReactorChecks.marked(test, "Расход топлива Oritech");
					core.disabledUntil = test.getLevel().getGameTime() + 100;
				})
				.thenExecuteAfter(4, () -> ReactorChecks.saved(test)).thenSucceed();
	}
}
