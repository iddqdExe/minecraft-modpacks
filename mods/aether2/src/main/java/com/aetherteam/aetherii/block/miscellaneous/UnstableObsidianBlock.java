package com.aetherteam.aetherii.block.miscellaneous;

import com.aetherteam.aetherii.block.MeltingBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;

public class UnstableObsidianBlock extends Block implements MeltingBehavior {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    public UnstableObsidianBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) {
        states.add(AGE);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(this, state, level, pos, random, AGE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block changed, Orientation orientation, boolean moving) {
        if (changed == this && !MeltingBehavior.supported(level, pos, this, 2)) {
            melt(state, level, pos, AGE);
        }
        super.neighborChanged(state, level, pos, changed, null, moving);
    }

    @Override
    public void melt(BlockState state, Level level, BlockPos pos, IntegerProperty age) {
        var lava = Blocks.LAVA.defaultBlockState();
        level.setBlockAndUpdate(pos, lava);
        level.neighborChanged(pos, lava.getBlock(), null);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean data) {
        return ItemStack.EMPTY;
    }
}
