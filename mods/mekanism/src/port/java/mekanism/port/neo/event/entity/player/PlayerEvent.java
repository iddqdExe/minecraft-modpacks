package mekanism.port.neo.event.entity.player;

import mekanism.port.bus.api.Event;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public abstract class PlayerEvent extends Event {
    private final @Nullable Player player;
    protected PlayerEvent(@Nullable Player player) { this.player = player; }
    public @Nullable Player getEntity() { return player; }

    public static final class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player player) { super(player); }
    }

    public static final class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player player) { super(player); }
    }

    public static final class PlayerChangedDimensionEvent extends PlayerEvent {
        public PlayerChangedDimensionEvent(Player player) { super(player); }
    }

    public static final class PlayerRespawnEvent extends PlayerEvent {
        public PlayerRespawnEvent(Player player) { super(player); }
    }

    public static final class StartTracking extends PlayerEvent {
        private final Entity target;
        public StartTracking(Player player, Entity target) { super(player); this.target = target; }
        public Entity getTarget() { return target; }
    }

    public static final class BreakSpeed extends PlayerEvent {
        private final BlockState state;
        private final @Nullable BlockPos pos;
        private float speed;

        public BreakSpeed(Player player, BlockState state, @Nullable BlockPos pos, float speed) {
            super(player);
            this.state = state;
            this.pos = pos;
            this.speed = speed;
        }
        public BlockState getState() { return state; }
        public Optional<BlockPos> getPosition() { return Optional.ofNullable(pos); }
        public float getNewSpeed() { return speed; }
        public void setNewSpeed(float value) { speed = value; }
    }

    public static final class ItemCraftedEvent extends PlayerEvent {
        private final ItemStack crafting;
        private final Container inventory;

        public ItemCraftedEvent(Player player, ItemStack crafting, Container inventory) {
            super(player);
            this.crafting = crafting;
            this.inventory = inventory;
        }

        public ItemStack getCrafting() { return crafting; }
        public Container getInventory() { return inventory; }
    }
}
