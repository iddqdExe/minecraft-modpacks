package com.aetherteam.aetherii.block.construction;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.PathBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AetherDirtPathBlock extends PathBlock {
    public AetherDirtPathBlock(Properties properties) {
        super(AetherIIBlocks.AETHER_DIRT, properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var placed = super.getStateForPlacement(context);
        return placed != null && placed.is(Blocks.DIRT) ? AetherIIBlocks.AETHER_DIRT.defaultBlockState() : placed;
    }

    @Override
    public void turnToBaseBlock(Entity source, BlockState state, Level level, BlockPos pos) {
        AetherFarmlandBlock.turnToDirt(state, level, pos);
    }
}
