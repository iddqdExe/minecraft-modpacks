package com.aetherteam.aetherii.block.portal;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;

public class PortalEffectsTests {
    @GameTest
    public void normalAndRotation(GameTestHelper h) {
        var rng = RandomSource.create(7);
        var portal = AetherIIBlocks.AETHER_PORTAL;
        for (var axis : Direction.Plane.HORIZONTAL.stream().map(Direction::getAxis).distinct().toList()) {
            int[] sides = new int[2];
            AetherPortalBlock.emit(BlockPos.ZERO, axis, rng, (point, motion) -> {
                double offset = point.get(axis) - 0.5;
                h.assertTrue(Math.abs(offset) == 0.25 && offset * motion.get(axis) >= 0, "Нормаль " + axis);
                h.assertTrue(Math.abs(motion.y) <= 0.25 && point.y >= 0 && point.y < 1, "Разброс");
                sides[offset < 0 ? 0 : 1]++;
            });
            h.assertTrue(sides[0] + sides[1] == 4, "Число частиц");
            var state = portal.defaultBlockState().setValue(AetherPortalBlock.AXIS, axis);
            h.assertTrue(state.rotate(Rotation.CLOCKWISE_90) == state.cycle(AetherPortalBlock.AXIS)
                    && state.rotate(Rotation.CLOCKWISE_180) == state, "Поворот рамки");
        }
        h.assertTrue(portal.getPortalTransitionTime(h.getLevel(), h.makeMockPlayer(GameType.CREATIVE)) >= 1, "Задержка");
        h.succeed();
    }
}
