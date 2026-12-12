package com.aetherteam.aetherii.block.construction;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AetherFarmlandBlock extends FarmlandBlock {
    public AetherFarmlandBlock(Properties properties) {
        super(AetherIIBlocks.AETHER_DIRT, properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var placed = super.getStateForPlacement(context);
        return placed != null && placed.is(Blocks.DIRT) ? AetherIIBlocks.AETHER_DIRT.defaultBlockState() : placed;
    }

    @Override
    public void turnToBaseBlock(Entity source, BlockState state, Level level, BlockPos pos) {
        turnToDirt(state, level, pos);
    }

    // Сохраняем тихую замену без дополнительной вибрации BLOCK_CHANGE.
    public static void turnToDirt(BlockState state, Level level, BlockPos pos) {
        var soil = AetherIIBlocks.AETHER_DIRT.defaultBlockState();
        level.setBlockAndUpdate(pos, pushEntitiesUp(state, soil, level, pos));
    }

    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(MOISTURE) != 0;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
        // В 26.3 у игрока отдельная проверка спавна. Сохраняем исходную механику Эфира.
        if (entity instanceof Player player) {
            if (level instanceof ServerLevel && distance > level.getRandom().nextFloat() + 0.5
                    && player.getBbHeight() * (player.getBbWidth() * player.getBbWidth()) > 0.512F) {
                turnToDirt(state, level, pos);
            }
            player.causeFallDamage(distance, 1, player.damageSources().fall());
            return;
        }
        super.fallOn(level, state, pos, entity, distance);
    }
}
