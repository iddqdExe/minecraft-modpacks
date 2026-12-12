package com.aetherteam.aetherii.block.construction;

import com.aetherteam.aetherii.blockentity.IcestoneBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEventListener;

interface IcestonePart extends EntityBlock {
    @Override
    default IcestoneBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IcestoneBlockEntity(pos, state);
    }

    @Override
    default <T extends BlockEntity> GameEventListener getListener(ServerLevel level, T entity) {
        return entity instanceof IcestoneBlockEntity ice ? ice.getListener() : null;
    }

    static boolean forward(Level level, BlockPos pos, int event, int value) {
        return level.getBlockEntity(pos) instanceof IcestoneBlockEntity ice && ice.triggerEvent(event, value);
    }
}
