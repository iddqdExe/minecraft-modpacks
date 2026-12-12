package mekanism.port.neo.event.entity;

import mekanism.port.bus.api.ICancellableEvent;
import mekanism.port.bus.api.Event;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public class EntityTeleportEvent extends Event implements ICancellableEvent {
    private final Entity entity;
    protected ServerLevel targetLevel;
    private double x, y, z;
    private boolean canceled;

    protected EntityTeleportEvent(Entity entity, ServerLevel level, double x, double y, double z) {
        this.entity = entity;
        this.targetLevel = level;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Entity getEntity() { return entity; }
    public net.minecraft.world.phys.Vec3 getTarget() { return new net.minecraft.world.phys.Vec3(x, y, z); }
    public ServerLevel getTargetLevel() { return targetLevel; }
    public double getTargetX() { return x; }
    public double getTargetY() { return y; }
    public double getTargetZ() { return z; }
    public void setTargetX(double x) { this.x = x; }
    public void setTargetY(double y) { this.y = y; }
    public void setTargetZ(double z) { this.z = z; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean canceled) { this.canceled = canceled; }
}
