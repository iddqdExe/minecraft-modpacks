package mekanism.port.testframework;

import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

public class PortRegressionTests {
    @GameTest
    public void deferredItemIdentity(GameTestHelper test) {
        var formula = new ItemStack(MekanismItems.CRAFTING_FORMULA.value());
        test.assertTrue(formula.is(MekanismItems.CRAFTING_FORMULA), "Потерян DeferredItem");
        var bin = new ItemStack(MekanismBlocks.BASIC_BIN.value());
        test.assertTrue(bin.is(MekanismBlocks.BASIC_BIN.getItemHolder()), "Потерян предмет блока");
        test.assertFalse(bin.is(MekanismItems.CRAFTING_FORMULA), "Совпали разные предметы");
        test.assertTrue(bin.is(bin.typeHolder()), "Нарушена идентичность ванильных holder");
        test.succeed();
    }
}
