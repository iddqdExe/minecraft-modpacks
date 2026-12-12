package mekanism.port.neo.event.entity;

import mekanism.port.bus.api.ICancellableEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class EntityJoinLevelEvent implements ICancellableEvent {
    private final Entity entity;
    private final Level level;
    private boolean canceled;
    public EntityJoinLevelEvent(Entity entity, Level level) { this.entity = entity; this.level = level; }
    public Level getLevel() { return level; }
    public Entity getEntity() { return entity; }
    public void setCanceled(boolean value) { canceled = value; }
    public boolean isCanceled() { return canceled; }
}
