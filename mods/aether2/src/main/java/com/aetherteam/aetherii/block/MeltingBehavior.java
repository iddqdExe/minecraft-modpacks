package com.aetherteam.aetherii.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public interface MeltingBehavior {
    default void tick(Block block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random, IntegerProperty age) {
        boolean insulated = random.nextInt(3) != 0 && supported(level, pos, block, 4);
        if (insulated) {
            level.scheduleTick(pos, block, random.nextIntBetweenInclusive(20, 40));
            return;
        }
        if (!ageOnce(level, pos, state, age, random)) return;

        // Каскад затрагивает ровно один слой. У соседей собственные отложенные тики.
        for (var face : Direction.values()) {
            var next = pos.relative(face);
            var neighbor = level.getBlockState(next);
            if (neighbor.is(block)) ageOnce(level, next, neighbor, age, random);
        }
    }

    static boolean supported(BlockGetter level, BlockPos center, Block block, int minimum) {
        return Direction.stream().map(center::relative).map(level::getBlockState)
                .filter(state -> state.is(block)).limit(minimum).count() == minimum;
    }

    private boolean ageOnce(ServerLevel level, BlockPos pos, BlockState state, IntegerProperty age, RandomSource random) {
        if (state.getValue(age) == 3) {
            melt(state, level, pos, age);
            return true;
        }
        level.setBlock(pos, state.cycle(age), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), random.nextIntBetweenInclusive(20, 40));
        return false;
    }

    void melt(BlockState state, Level level, BlockPos pos, IntegerProperty age);
}
