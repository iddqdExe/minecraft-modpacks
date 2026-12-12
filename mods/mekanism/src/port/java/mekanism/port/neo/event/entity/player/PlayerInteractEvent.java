package mekanism.port.neo.event.entity.player;

import mekanism.port.bus.api.ICancellableEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PlayerInteractEvent {
    private PlayerInteractEvent() {}

    public static final class RightClickBlock extends PlayerEvent implements ICancellableEvent {
        private final InteractionHand hand;
        private final BlockPos pos;
        private TriState block = TriState.DEFAULT;
        private TriState item = TriState.DEFAULT;
        private boolean canceled;

        public RightClickBlock(Player player, InteractionHand hand, BlockPos pos) {
            super(player);
            this.hand = hand;
            this.pos = pos;
        }

        public InteractionHand getHand() { return hand; }
        public BlockPos getPos() { return pos; }
        public Level getLevel() { return getEntity().level(); }
        public TriState getUseBlock() { return block; }
        public TriState getUseItem() { return item; }
        public void setUseBlock(TriState value) { block = value; }
        public void setUseItem(TriState value) { item = value; }
        public boolean isCanceled() { return canceled; }
        public void setCanceled(boolean value) { canceled = value; }
    }
}
