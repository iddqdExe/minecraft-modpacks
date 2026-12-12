package io.github.iddqdexe.sbscore.portal.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class NoAetherTests {
	@GameTest
	public void ordinaryWater(GameTestHelper h) {
		var loader = FabricLoader.getInstance();
		boolean mekanism = "mekanism".equals(System.getProperty("sbs.portalTests"));
		h.assertTrue(!loader.isModLoaded("aether_ii") && loader.isModLoaded("mekanism") == mekanism
				&& loader.isModLoaded("sbs_core"), "Состав модов");
		var player = h.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		var pos = h.absolutePos(new BlockPos(3, 1, 3));
		var level = h.getLevel();
		PortalFixture.frame(level, pos, Direction.EAST, Blocks.GLOWSTONE);
		if (mekanism) {
			var core = PortalFixture.stack("mekanism:teleportation_core", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, core);
			player.gameMode.useItemOn(player, level, core, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			h.assertTrue(core.getCount() == 1 && level.isEmptyBlock(pos.above()), "Расход ядра без Aether");
		}
		level.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
		h.assertTrue(level.getBlockState(pos.above()).is(Blocks.WATER), "Вода без Aether");
		h.succeed();
	}
}
