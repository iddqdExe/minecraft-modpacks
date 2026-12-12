package io.github.iddqdexe.sbscore.five;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.ScoreHolder;

public class FiveGameTest {
	@GameTest
	public void withoutMekanism(GameTestHelper test) {
		test.assertFalse(FabricLoader.getInstance().isModLoaded("mekanism"), "На стенде есть Mekanism");
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < 5; i++) {
			var drop = test.spawnItem(Items.IRON_INGOT, new BlockPos(2, 2, 2));
			drop.setNoPickUpDelay();
			drop.playerTouch(player);
		}
		test.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 5, "Подбор слитков");
		test.startSequence().thenExecuteAfter(20, () -> {
			var board = test.getLevel().getScoreboard();
			var objective = board.getObjective("tlr_tech");
			test.assertTrue(objective == null || board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#five"), objective) == null,
					"Зачёт без Mekanism");
		}).thenSucceed();
	}
}
