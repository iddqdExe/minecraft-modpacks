package com.aetherteam.aetherii.block.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

public class IcestoneSlabBlock extends SlabBlock implements IcestonePart {
    public IcestoneSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int value) {
        return IcestonePart.forward(level, pos, event, value);
    }
}
