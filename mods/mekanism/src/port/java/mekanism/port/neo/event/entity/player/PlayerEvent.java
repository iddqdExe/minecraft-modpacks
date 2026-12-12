package mekanism.port.neo.event.entity.player;

import mekanism.port.bus.api.Event;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public abstract class PlayerEvent extends Event {
    private final @Nullable Player player;
    protected PlayerEvent(@Nullable Player player) { this.player = player; }
    public @Nullable Player getEntity() { return player; }
}
