package mekanism.port.neo.event.level;

import mekanism.port.bus.api.ICancellableEvent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockDropsEvent implements ICancellableEvent {
    private final List<ItemEntity> drops;
    private int experience;
    private boolean canceled;

    public BlockDropsEvent(ServerLevel level, BlockPos pos, BlockState state, BlockEntity tile, List<ItemEntity> drops,
                           Entity entity, ItemStack tool) {
        this.drops = drops;
    }
    public List<ItemEntity> getDrops() { return drops; }
    public int getDroppedExperience() { return experience; }
    public void setDroppedExperience(int value) { experience = value; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
