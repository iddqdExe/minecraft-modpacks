package mekanism.port.neo.event.level.block;

import mekanism.port.bus.api.ICancellableEvent;
import mekanism.port.bus.api.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public final class BreakBlockEvent extends Event implements ICancellableEvent {
    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState state;
    private final Player player;
    private boolean canceled;

    public BreakBlockEvent(LevelAccessor level, BlockPos pos, BlockState state, Player player) {
        this.level = level;
        this.pos = pos.immutable();
        this.state = state;
        this.player = player;
    }

    public LevelAccessor getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    public Player getPlayer() { return player; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
