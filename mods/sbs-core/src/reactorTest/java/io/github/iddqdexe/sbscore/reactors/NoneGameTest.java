package io.github.iddqdexe.sbscore.reactors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public class NoneGameTest {
	@GameTest
	public void noReactors(GameTestHelper test) {
		for (var mod : new String[]{"powah", "oritech", "mekanism", "mekanismgenerators"}) {
			test.assertFalse(FabricLoader.getInstance().isModLoaded(mod), "Лишний мод " + mod);
		}
		test.startSequence().thenExecuteAfter(20, () -> {
			test.assertTrue(test.getLevel().getScoreboard().getObjective("tlr_tech") == null,
					"Без реакторов цель не создаётся");
		}).thenSucceed();
	}
}
