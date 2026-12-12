package io.github.iddqdexe.sbscore.portal.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class AetherOnlyTests {
	@GameTest
	public void originalTag(GameTestHelper h) {
		var f = new PortalFixture(h);
		f.frame();
		f.use(new ItemStack(Items.STICK));
		h.assertTrue(f.open(), "Без Mekanism активатор из тега должен работать");
		h.succeed();
	}

	@GameTest
	public void originalWater(GameTestHelper h) {
		h.assertTrue(!FabricLoader.getInstance().isModLoaded("mekanism"), "Загружен Mekanism");
		var f = new PortalFixture(h);
		f.frame();
		f.level.setBlockAndUpdate(f.base.above(), Blocks.WATER.defaultBlockState());
		h.assertTrue(f.open(), "Без Mekanism вода должна открывать портал");
		h.succeed();
	}

	@GameTest
	public void originalItem(GameTestHelper h) {
		var f = new PortalFixture(h);
		f.level.setBlockAndUpdate(f.base, Blocks.STONE.defaultBlockState());
		var item = PortalFixture.stack("aether_ii:aether_portal_frame", 1);
		f.use(item);
		h.assertTrue(item.isEmpty() && f.level.getBlockState(f.base.above(2)).is(f.portal), "Штатная готовая рамка");
		h.succeed();
	}
}
