package mekanism.port.tests;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;

import static mekanism.port.tests.Rig.ROOM;

public class DeepLineTests {
    @GameTest(structure = ROOM, maxTicks = 18_000)
    public void injectOre(GameTestHelper test) {
        new DeepLine(test).inject(Items.IRON_ORE, 1, 4);
    }

    @GameTest(structure = ROOM, maxTicks = 18_000)
    public void injectRaw(GameTestHelper test) {
        new DeepLine(test).inject(Items.RAW_IRON, 3, 8);
    }

    @GameTest(structure = ROOM, maxTicks = 18_000)
    public void injectBlock(GameTestHelper test) {
        new DeepLine(test).inject(Items.RAW_IRON_BLOCK, 1, 24);
    }
}
