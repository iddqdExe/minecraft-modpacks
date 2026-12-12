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

    @GameTest(structure = ROOM, maxTicks = 32_000)
    public void dissolveOre(GameTestHelper test) {
        new DeepSlurryLine(test).dissolve(Items.IRON_ORE, 1, 1_000, 5_000, 5);
    }

    @GameTest(structure = ROOM, maxTicks = 32_000)
    public void dissolveRaw(GameTestHelper test) {
        new DeepSlurryLine(test).dissolve(Items.RAW_IRON, 3, 2_000, 10_000, 10);
    }

    @GameTest(structure = ROOM, maxTicks = 32_000)
    public void dissolveBlock(GameTestHelper test) {
        new DeepSlurryLine(test).dissolve(Items.RAW_IRON_BLOCK, 1, 6_000, 30_000, 30);
    }

    @GameTest(structure = ROOM, maxTicks = 5_000)
    public void continuousInjection(GameTestHelper test) {
        new DeepLine(test).continuousInjection();
    }

    @GameTest(structure = ROOM, maxTicks = 7_000)
    public void continuousDissolution(GameTestHelper test) {
        new DeepSlurryLine(test).continuousDissolution();
    }
}
