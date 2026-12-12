package mekanism.port.neo.event.tick;

import net.minecraft.world.entity.Entity;

public interface EntityTickEvent {
    record Post(Entity getEntity) implements EntityTickEvent {}
}
