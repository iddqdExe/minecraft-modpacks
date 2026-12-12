package mekanism.port.neo.event.entity.living;

import mekanism.port.bus.api.Event;
import mekanism.port.neo.common.damagesource.DamageContainer;
import net.minecraft.world.entity.LivingEntity;

public final class LivingShieldBlockEvent extends Event {
    private final LivingEntity entity;
    private final DamageContainer container;
    private float damage;
    private boolean blocked;

    public LivingShieldBlockEvent(LivingEntity entity, DamageContainer container, float damage, boolean blocked) {
        this.entity = entity;
        this.container = container;
        this.blocked = blocked;
        setBlockedDamage(damage);
    }

    public LivingEntity getEntity() { return entity; }
    public DamageContainer getContainer() { return container; }
    public boolean getBlocked() { return blocked; }
    public void setBlocked(boolean value) { blocked = value; }
    public float getBlockedDamage() { return blocked ? damage : 0; }
    public void setBlockedDamage(float value) { damage = Math.clamp(value, 0, container.getNewDamage()); }
}
