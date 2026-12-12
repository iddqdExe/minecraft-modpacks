package com.aetherteam.aetherii.blockentity;

import com.aetherteam.aetherii.block.utility.SkyrootBedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class SkyrootBedBlockEntity extends BlockEntity {
    public SkyrootBedBlockEntity(BlockPos pos, BlockState state) {
        super(AetherIIBlockEntityTypes.SKYROOT_BED, pos, state);
    }

    public DyeColor getColor() {
        return ((SkyrootBedBlock) getBlockState().getBlock()).getColor();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
