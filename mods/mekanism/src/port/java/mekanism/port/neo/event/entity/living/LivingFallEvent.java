package mekanism.port.neo.event.entity.living;

import mekanism.port.bus.api.ICancellableEvent;
import net.minecraft.world.entity.LivingEntity;

public final class LivingFallEvent implements ICancellableEvent {
    private final LivingEntity entity;
    private final float multiplier;
    private double distance;
    private boolean canceled;
    public LivingFallEvent(LivingEntity entity, double distance, float multiplier) {
        this.entity = entity;
        this.multiplier = multiplier;
        this.distance = distance;
    }
    public LivingEntity getEntity() { return entity; }
    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }
    public float getDamageMultiplier() { return multiplier; }
    public void setCanceled(boolean value) { canceled = value; }
    public boolean isCanceled() { return canceled; }
}
