package rearth.oritech.port.mc;


import rearth.oritech.port.mc.BlockPosHelper;import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

/** Методы BlockPos, которые были в 26.1 и пропали в 26.3. */
public final class BlockPosHelper {
    private BlockPosHelper() {
    }

    /** Как конструктор BlockPos(Vec3i) до 26.3. */
    public static BlockPos of(Vec3i vector) {
        return new BlockPos(vector.getX(), vector.getY(), vector.getZ());
    }

    /**
     * Позиции в коробке ±x, ±y, ±z вокруг центра по возрастанию манхэттенского расстояния, как
     * BlockPosHelper.withinManhattan(center, x, y, z) до 26.3 (в 26.3 осталась только форма с одним радиусом).
     */
    public static Iterable<BlockPos> withinManhattan(BlockPos center, int xSize, int ySize, int zSize) {
        List<BlockPos> positions = new ArrayList<>((2 * xSize + 1) * (2 * ySize + 1) * (2 * zSize + 1));
        for (int dx = -xSize; dx <= xSize; dx++) {
            for (int dy = -ySize; dy <= ySize; dy++) {
                for (int dz = -zSize; dz <= zSize; dz++) {
                    positions.add(center.offset(dx, dy, dz));
                }
            }
        }
        positions.sort(Comparator.comparingInt(pos -> pos.distManhattan(center)));
        return positions;
    }
}
