package rearth.oritech.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.port.mc.BlockPosHelper;

import java.util.ArrayList;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockPosHelperTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void withinManhattanCoversWholeBoxNearestFirst() {
        var center = new BlockPos(10, 64, -5);
        var positions = new ArrayList<BlockPos>();
        BlockPosHelper.withinManhattan(center, 1, 1, 1).forEach(positions::add);

        assertEquals(27, positions.size());
        assertEquals(27, new HashSet<>(positions).size());
        assertEquals(center, positions.getFirst());
        for (int i = 1; i < positions.size(); i++) {
            assertTrue(positions.get(i - 1).distManhattan(center) <= positions.get(i).distManhattan(center));
        }
    }

    @Test
    void withinManhattanUsesSeparateAxisSizes() {
        var center = BlockPos.ZERO;
        var count = 0;
        for (var pos : BlockPosHelper.withinManhattan(center, 2, 0, 1)) {
            count++;
            assertTrue(Math.abs(pos.getX()) <= 2);
            assertEquals(0, pos.getY());
            assertTrue(Math.abs(pos.getZ()) <= 1);
        }
        assertEquals(5 * 1 * 3, count);
    }

    @Test
    void ofCopiesVector() {
        assertEquals(new BlockPos(3, -7, 12), BlockPosHelper.of(new Vec3i(3, -7, 12)));
    }
}
