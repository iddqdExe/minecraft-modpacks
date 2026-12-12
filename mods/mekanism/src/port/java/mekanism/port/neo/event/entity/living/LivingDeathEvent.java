package mekanism.port.neo.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;

public record LivingDeathEvent(LivingEntity getEntity, DamageSource getSource) {}
