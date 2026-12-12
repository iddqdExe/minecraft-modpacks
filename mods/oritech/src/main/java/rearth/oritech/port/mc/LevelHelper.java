package rearth.oritech.port.mc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Методы уровня и блоков, которых нет в ванили 26.3 (были патчами NeoForge или убраны). */
public final class LevelHelper {
    private LevelHelper() {
    }

    /**
     * Как Level.markAndNotifyBlock NeoForge: после смены блока без обновлений рассылает их —
     * клиентам, соседям, компараторам и формам соседних блоков.
     */
    public static void markAndNotifyBlock(Level level, BlockPos pos, BlockState oldState, BlockState newState, int flags, int recursionLeft) {
        var current = level.getBlockState(pos);
        if (current != newState) {
            return;
        }
        if (oldState != current) {
            level.setBlocksDirty(pos, oldState, current);
        }
        if ((flags & Block.UPDATE_CLIENTS) != 0 && (!level.isClientSide() || (flags & Block.UPDATE_INVISIBLE) == 0)) {
            level.sendBlockUpdated(pos, oldState, newState, flags);
        }
        if ((flags & Block.UPDATE_NEIGHBORS) != 0) {
            level.updateNeighborsAt(pos, oldState.getBlock());
            if (!level.isClientSide() && newState.hasAnalogOutputSignal()) {
                level.updateNeighbourForOutputSignal(pos, newState.getBlock());
            }
        }
        if ((flags & Block.UPDATE_KNOWN_SHAPE) == 0 && recursionLeft > 0) {
            int neighbourFlags = flags & ~(Block.UPDATE_NEIGHBORS | Block.UPDATE_SUPPRESS_DROPS);
            oldState.updateIndirectNeighbourShapes(level, pos, neighbourFlags, recursionLeft - 1);
            newState.updateNeighbourShapes(level, pos, neighbourFlags, recursionLeft - 1);
            newState.updateIndirectNeighbourShapes(level, pos, neighbourFlags, recursionLeft - 1);
        }
    }

    /** Как BlockState.blocksMotion() до 26.3: твёрдый блок, кроме паутины и ростка бамбука. */
    public static boolean blocksMotion(BlockState state) {
        return !state.is(Blocks.COBWEB) && !state.is(Blocks.BAMBOO_SAPLING) && state.isSolid();
    }
}
