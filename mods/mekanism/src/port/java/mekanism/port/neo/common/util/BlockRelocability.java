package mekanism.port.neo.common.util;

import java.util.Set;
import mekanism.port.neo.common.Tags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

public sealed interface BlockRelocability {
    enum Yes implements BlockRelocability { INSTANCE }
    enum No implements BlockRelocability { INSTANCE }
    record Multiblock(Set<BlockPos> requiredPositions) implements BlockRelocability {}

    default boolean isRelocatable(Set<BlockPos> moved) {
        return this == Yes.INSTANCE || this instanceof Multiblock multi && moved.containsAll(multi.requiredPositions());
    }

    interface Provider {
        BlockRelocability getRelocability(LevelReader level, BlockPos pos, BlockState state);
    }

    static BlockRelocability get(LevelReader level, BlockPos pos, BlockState state) {
        if (state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED)) return No.INSTANCE;
        return state.getBlock() instanceof Provider provider ? provider.getRelocability(level, pos, state) : Yes.INSTANCE;
    }
}
