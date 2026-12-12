package mekanism.port.neo.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

public interface LivingEvent {
    record LivingJumpEvent(LivingEntity getEntity) implements LivingEvent {}
}
