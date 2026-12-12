package io.github.iddqdexe.sbscore.navigation;

import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public class CompassGameTest {
	@GameTest
	public void access(GameTestHelper test) {
		// Не меняем табло мира, даже если на стенде уже есть машины или другие игроки.
		var board = new Scoreboard();
		test.assertFalse(TravelCompass.unlocked(board), "Без табло");
		test.assertTrue(board.getObjective("tlr_tech") == null, "Компас не создаёт табло");
		var tech = board.addObjective("tlr_tech", ObjectiveCriteria.DUMMY, Component.empty(),
				ObjectiveCriteria.RenderType.INTEGER, false, null);
		var five = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#five"), tech);
		five.set(1);
		test.assertFalse(TravelCompass.unlocked(board), "Только линия");
		var reactor = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#reactor"), tech);
		for (int x = 0; x <= 2; x++) {
			for (int y = 0; y <= 2; y++) {
				five.set(x);
				reactor.set(y);
				test.assertValueEqual(TravelCompass.unlocked(board), x == 1 && y == 1, "Флаги " + x + ", " + y);
			}
		}
		test.succeed();
	}

	@GameTest
	public void selection(GameTestHelper test) {
		var stack = new ItemStack(Items.COMPASS);
		var point = Optional.of(GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO));
		test.assertTrue(Destination.read(stack) == null, "Обычный компас");
		for (var target : Destination.values()) {
			Destination.switchTarget(stack);
			test.assertValueEqual(Destination.read(stack.copy()), target, "Выбор на предмете");
			var tracker = stack.get(DataComponents.LODESTONE_TRACKER);
			test.assertTrue(!tracker.tracked() && tracker.target().isEmpty(), "Нет старой стрелки");
			stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(point, false));
		}
		Destination.switchTarget(stack);
		test.assertValueEqual(Destination.read(stack), Destination.FORTRESS, "Возврат к первой цели");
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(point, true));
		test.assertTrue(Destination.read(stack) == null, "Привязку к магнетиту сохраняем");
		test.succeed();
	}
}
