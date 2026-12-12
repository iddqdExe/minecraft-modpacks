package com.aetherteam.aetherii.block.natural;

import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

public class OrangeTreeBlock extends AetherBushBlock implements BonemealableBlock {
    public static final int SINGLE_AGE_MAX = 1;
    public static final int DOUBLE_AGE_MAX = 4;

    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_4;

    private static final VoxelShape AGE_0_BOTTOM_SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 10.0D, 12.0D);
    private static final VoxelShape AGE_1_BOTTOM_SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 15.0D, 12.0D);
    private static final VoxelShape AGE_2_TOP_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 10.0D, 14.0D);
    private static final VoxelShape GENERAL_TOP_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 14.0D, 14.0D);
    private static final VoxelShape GENERAL_BOTTOM_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public OrangeTreeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int age = state.getValue(AGE);
        DoubleBlockHalf doubleBlockHalf = state.getValue(HALF);
        if (doubleBlockHalf == DoubleBlockHalf.LOWER) { // Handles age-dependent shape for the bottom block of an Orange Tree.
            switch(age) {
                case 0 -> {
                    return AGE_0_BOTTOM_SHAPE;
                }
                case 1 -> {
                    return AGE_1_BOTTOM_SHAPE;
                }
                default -> {
                    return GENERAL_BOTTOM_SHAPE;
                }
            }
        } else { // Handles age-dependent shape for the top block of an Orange Tree.
            if (age == 2) {
                return AGE_2_TOP_SHAPE;
            } else {
                return GENERAL_TOP_SHAPE;
            }
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader levelReader, ScheduledTickAccess scheduledTickAccess, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource randomSource) {
        Direction partner = upper(state) ? Direction.DOWN : Direction.UP;
        if (direction == partner && (!neighborState.is(this) || upper(state) == upper(neighborState))) {
            return Blocks.AIR.defaultBlockState();
        }
        if (direction == Direction.DOWN && !state.canSurvive(levelReader, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, levelReader, scheduledTickAccess, pos, direction, neighborPos, neighborState, randomSource);
    }

    private static boolean upper(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < DOUBLE_AGE_MAX;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        DoubleBlockHalf doubleBlockHalf = state.getValue(HALF);
        int age = state.getValue(AGE);
        if (age < DOUBLE_AGE_MAX && level.getRawBrightness(pos.above(), 0) >= 9 && (random.nextInt(15) == 0)) { // Whether the Orange Tree is able to grow.
            age += 1;
            BlockState blockState = state.setValue(AGE, age);
            if (age > SINGLE_AGE_MAX && doubleBlockHalf == DoubleBlockHalf.LOWER) { // Growing for the double block state.
                OrangeTreeBlock.placeAt(level, blockState, pos, 2);
            } else { // Growing for the single block state.
                level.setBlock(pos, blockState, 2);
            }
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(blockState));
        }
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!state.is(this) || !upper(state)) return super.canSurvive(state, level, pos);
        var trunk = level.getBlockState(pos.below());
        return trunk.is(this) && !upper(trunk);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide() || state.getValue(AGE) <= SINGLE_AGE_MAX) {
            return super.playerWillDestroy(level, pos, state, player);
        }
        // Если заранее убрать низ спелого дерева, обновление соседей удалит и крону.
        // Тогда сервер пропустит playerDestroy и не восстановит дерево после сбора.
        boolean creative = player.isCreative();
        if (creative || !keepsBlockOnBreak(state)) {
            DoublePlantBlock.preventDropFromBottomPart(level, pos, state, player);
        }
        if (creative) return super.playerWillDestroy(level, pos, state, player);

        BlockPos crown = upper(state) ? pos : pos.above();
        var harvest = state.setValue(HALF, DoubleBlockHalf.LOWER);
        dropResources(harvest, level, crown, null, player, player.getMainHandItem());
        return super.playerWillDestroy(level, crown, state, player);
    }

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        DoubleBlockHalf doubleBlockHalf = state.getValue(HALF);
        int age = state.getValue(AGE);
        if (age > SINGLE_AGE_MAX) { // Destroying for the double block state.
            super.playerDestroy(level, player, pos, Blocks.AIR.defaultBlockState(), blockEntity, tool); // Replaces the entire blocks with air.
            if (age == DOUBLE_AGE_MAX) { // If the Orange Tree had Oranges, the age is reverted to represent harvesting, instead of the entire block being broken.
                if (doubleBlockHalf == DoubleBlockHalf.UPPER) {
                    pos = pos.below();
                }
                OrangeTreeBlock.placeAt(level, state.setValue(AGE, age - 1), pos, 2);
            }
        } else { // Destroying for the single block state.
            super.playerDestroy(level, player, pos, state, blockEntity, tool);
        }
    }

    public static boolean keepsBlockOnBreak(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER && state.getValue(AGE) == DOUBLE_AGE_MAX;
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
        super.onExplosionHit(state, level, pos, explosion, onHit);
        int age = state.getValue(AGE);
        if (age == DOUBLE_AGE_MAX) {
            OrangeTreeBlock.placeAt(level, state.setValue(AGE, age - 1), pos, 2);
        }
    }

    public static void placeAt(LevelAccessor level, BlockState state, BlockPos pos, int flags) {
        DoublePlantBlock.placeAt(level, state, pos, flags);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        DoubleBlockHalf doubleBlockHalf = state.getValue(HALF);
        int i = Math.min(DOUBLE_AGE_MAX, state.getValue(AGE) + 1);
        if (i > SINGLE_AGE_MAX && (level.isEmptyBlock(pos.above()) || level.getBlockState(pos.above()).is(this))) { // Growing for the double block state.
            if (doubleBlockHalf == DoubleBlockHalf.UPPER) {
                pos = pos.below();
            }
            OrangeTreeBlock.placeAt(level, state.setValue(AGE, i), pos, 2);
        } else { // Growing for the single block state.
            level.setBlock(pos, state.setValue(AGE, i), 2);
        }
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return random.nextFloat() <= 0.75F;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return state.getValue(AGE) < DOUBLE_AGE_MAX;
    }

    @SuppressWarnings("deprecation")
    @Override
    public long getSeed(BlockState state, BlockPos pos) {
        return super.getSeed(state, upper(state) ? pos.below() : pos);
    }
}
