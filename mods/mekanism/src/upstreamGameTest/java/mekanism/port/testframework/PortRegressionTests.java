package mekanism.port.testframework;

import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.port.testframework.mixin.TemplateAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

public class PortRegressionTests {
    @GameTest
    public void templateOrderIgnoresNbt(GameTestHelper test) {
        var id = "mekanismtests:palette_order";
        var structure = StructureTemplateBuilder.withSize(2, 1, 2)
                .set(1, 0, 0, Blocks.STONE.defaultBlockState())
                .set(0, 0, 1, Blocks.BARREL.defaultBlockState(), new CompoundTag()).build();
        var server = test.getLevel().getServer();
        DynamicTest.install(server, id, structure);
        var installed = server.getStructureTemplateManager().get(Identifier.parse(id)).orElseThrow();
        var first = ((TemplateAccess) installed).mekanismtests$palettes().getFirst().blocks().getFirst();
        test.assertValueEqual(new BlockPos(0, 0, 1), first.pos(), "Порядок установки блоков с NBT");
        test.succeed();
    }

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
