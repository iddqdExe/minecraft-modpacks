package com.aetherteam.aetherii.block.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

public class IcestoneStairsBlock extends StairBlock implements IcestonePart {
    public IcestoneStairsBlock(BlockState state, Properties properties) {
        super(state, properties);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int value) {
        return IcestonePart.forward(level, pos, event, value);
    }
}
