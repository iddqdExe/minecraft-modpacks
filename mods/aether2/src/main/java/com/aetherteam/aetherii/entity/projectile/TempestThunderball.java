package com.aetherteam.aetherii.entity.projectile;

import com.aetherteam.aetherii.client.sound.AetherIISoundEvents;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDamageTypes;
import com.aetherteam.aetherii.effect.AetherIIMobEffects;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.ElectricField;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class TempestThunderball extends AbstractHurtingProjectile {
    private int ticksInAir;

    public TempestThunderball(EntityType<? extends TempestThunderball> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public TempestThunderball(Level level, LivingEntity shooter, double accelX, double accelY, double accelZ) {
        super(AetherIIEntityTypes.TEMPEST_THUNDERBALL, shooter, new Vec3(accelX, accelY, accelZ), level);
        this.setNoGravity(true);
    }

    @Override
    public void tick() {
        if (!onGround()) ticksInAir++;
        updateFluidInteraction();
        SkyBallFlight.THUNDER.advance(this, ticksInAir, getInertia(), getTrailParticle(),
                this::canHitEntity, this::onHit, this::applyEffectsFromBlocks);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            this.discard();
        }

        this.spawnElectricCircle(result.getLocation().x(), result.getLocation().z());
    }

    private void spawnElectricCircle(double x, double z) {
        this.level().explode(this, this.getX(), this.getY(), this.getZ(), 1.0F, false, Level.ExplosionInteraction.NONE);
        ElectricField electricCircle = new ElectricField(this.level(), x, this.getY(), z);

        electricCircle.setCustomParticle(this.getTrailParticle());
        electricCircle.setOwner((LivingEntity) this.getOwner());
        electricCircle.setRadius(2.5F);
        electricCircle.setRadiusOnUse(-0.5F);
        electricCircle.setWaitTime(10);
        electricCircle.setDuration(80);

        electricCircle.addEffect(new MobEffectInstance(AetherIIMobEffects.ELECTRIC_SHOCK, 1, 0, false, false, false));
        electricCircle.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 1, false, false, false));

        this.level().addFreshEntity(electricCircle);
        electricCircle.playSound(AetherIISoundEvents.ENTITY_ELECTRIC_FIELD_CREATE);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide()) {
            Entity entity = result.getEntity();
            if (entity instanceof LivingEntity livingEntity) {
                if (livingEntity.level() instanceof ServerLevel serverLevel) {
                    if (this.getOwner() instanceof LivingEntity livingOwner) {
                        livingEntity.hurtServer(serverLevel, AetherIIDamageTypes.indirectEntityDamageSource(livingEntity.level(), AetherIIDamageTypes.SHOCK, this, livingOwner), 3.0F);
                    } else {
                        livingEntity.hurtServer(serverLevel, AetherIIDamageTypes.damageSource(livingEntity.level(), AetherIIDamageTypes.SHOCK), 3.0F);
                    }
                }
            }
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("TicksInAir", this.ticksInAir);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.ticksInAir = input.getIntOr("TicksInAir", 0);
    }
}
