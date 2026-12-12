package com.aetherteam.aetherii.entity.monster;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.client.sound.AetherIISoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

public class Swet extends Monster {
    public static int JUMP_EVENT = 100;
    public static int LAND_EVENT = 101;
    public static int DISSOLVE_EVENT = 102;

    private static final EntityDataAccessor<Boolean> DATA_MID_JUMP_ID = SynchedEntityData.defineId(Swet.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_WATER_DAMAGE_ID = SynchedEntityData.defineId(Swet.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FOOD_SATURATION_ID = SynchedEntityData.defineId(Swet.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SWET_SCALE_ID = SynchedEntityData.defineId(Swet.class, EntityDataSerializers.FLOAT);

    public final Overlay overlay;

    public AnimationState jumpAnimationState = new AnimationState();
    public AnimationState groundAnimationState = new AnimationState();

    private boolean wasOnGround;

    public Swet(EntityType<? extends Swet> type, Level level) {
        super(type, level);
        this.moveControl = new Swet.SwetMoveControl(this);
        this.xpReward = 5;
        this.overlay = Overlay.create(type.toShortString());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new HuntGoal(this));
        this.goalSelector.addGoal(2, new SwetRandomDirectionGoal(this));
        this.goalSelector.addGoal(4, new SwetKeepOnJumpingGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true, (target, level) -> target instanceof Player player && this.canLatch(player)));
    }

    public static AttributeSupplier.Builder createMobAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.FOLLOW_RANGE, 14.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MID_JUMP_ID, false);
        builder.define(DATA_WATER_DAMAGE_ID, 0.0F);
        builder.define(DATA_FOOD_SATURATION_ID, 1.0F);
        builder.define(DATA_SWET_SCALE_ID, 0.95F);
    }

    public static boolean checkSwetSpawnRules(EntityType<Swet> entityType, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(AetherIITags.Blocks.SWET_SPAWNABLE_ON) && level.getDifficulty() != Difficulty.PEACEFUL && isDarkEnoughToSpawn(level, pos, random) && checkMobSpawnRules(entityType, level, reason, pos, random);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == JUMP_EVENT) {
            this.spawnSprintParticle();
            this.groundAnimationState.stop();
            this.jumpAnimationState.start(this.tickCount);
        } else if (id == LAND_EVENT) {
            this.jumpAnimationState.stop();
            this.groundAnimationState.start(this.tickCount);
        } else if (id == DISSOLVE_EVENT) {
            for (int i = 0; i < 10; i++) {
                double f = this.getRandom().nextFloat() * Mth.TWO_PI;
                double f1 = this.getRandom().nextFloat() * this.getDimensions(this.getPose()).width() + 0.25F;
                double f2 = (this.getRandom().nextFloat() * this.getDimensions(this.getPose()).height()) - (this.getRandom().nextGaussian() * 0.02 * 10.0);
                double f3 = Mth.sin((float) f) * f1;
                double f4 = Mth.cos((float) f) * f1;
                this.level().addParticle(ParticleTypes.SPLASH, this.getX() + f3, this.getY() + f2, this.getZ() + f4, f3 * 1.5 + this.getDeltaMovement().x(), 4.0, f4 * 1.5 + this.getDeltaMovement().z());
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        // Handle dissolving in water.
        if (this.isInWater() || level().isRainingAt(new BlockPos(((int) position().x()), ((int) position().y()), ((int) position().z())))) {
            this.spawnDissolveParticles();
            if (this.getWaterDamage() < 1.0F) {
                this.setWaterDamage(this.getWaterDamage() + 0.05F);
                if (this.getSwetScale() > 0.0F) {
                    this.setSwetScale(Math.max(0.0F, this.getSwetScale() - 0.05F));
                }
            }
        } else if (this.isWaterDamaged()) {
            this.setWaterDamage(this.getWaterDamage() - 0.001F);
        } else if (!this.isWaterDamaged() && this.getSwetScale() < 0.95F) {
            this.setSwetScale(Math.min(this.getSwetScale() + 0.001F, 0.95F));
        }

        super.tick();

        if (this.onGround() && !this.wasOnGround) {
            this.playSound(this.getSquishSound(), this.getSoundVolume(), ((this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.2F + 1.0F) / 0.8F);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.broadcastEntityEvent(this, (byte) LAND_EVENT);
            }
        }

        if (this.getFoodSaturation() > 0) {
            this.setFoodSaturation(this.getFoodSaturation() - 0.001F);
            if (this.getSwetScale() > 0.95F) {
                this.setSwetScale(Math.max(0.95F, this.getSwetScale() - 0.00005F));
            }
        }

        if (!this.isNoAi()) {
            this.wasOnGround = this.onGround();
        }
    }

    public void spawnDissolveParticles() {
        if (this.level() instanceof ServerLevel level) {
            level.broadcastEntityEvent(this, (byte) DISSOLVE_EVENT);
        }
    }

    public boolean canLatch(Player player) {
        return !player.isInWater()
                && player.getFoodData().getFoodLevel() > 0
                && this.getFoodSaturation() <= 3
                && !this.isWaterDamaged()
                && this.getSwetScale() >= 0.95F
                && player.getAttachedOrCreate(AetherIIDataAttachments.SWET_LATCH).canLatchOn();
    }

    public boolean processSucking(Player player) {
        if (player.tickCount % 20 == 0) {
            player.causeFoodExhaustion(4.0F);
            this.setFoodSaturation(this.getFoodSaturation() + 1.0F);
        }
        this.setSwetScale(this.getSwetScale() + 0.0025F);
        return this.getFoodSaturation() >= 8 || player.getFoodData().getFoodLevel() <= 0;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float scale = Mth.clamp(this.getSwetScale(), 0.6F, 1.25F);
        return EntityDimensions.scalable(scale, scale).withEyeHeight(scale / 2.0F);
    }

    protected int getJumpDelay() {
        return this.getRandom().nextInt(20) + 10;
    }

    @Override
    protected float getJumpPower() {
        float jumpPower = super.getJumpPower();
        if (this.isInWall()) {
            jumpPower = 0.75F;
        } else if (this.isWaterDamaged()) {
            jumpPower = jumpPower * 0.5F;
        } else if (this.getSwetScale() > 0.95F) {
            jumpPower = jumpPower * (1.0F - (this.getSwetScale() - 0.95F));
        }
        return jumpPower;
    }

    public boolean isWaterDamaged() {
        return this.getWaterDamage() > 0.0F;
    }

    public float getWaterDamage() {
        return this.getEntityData().get(DATA_WATER_DAMAGE_ID);
    }

    public void setWaterDamage(float scale) {
        this.getEntityData().set(DATA_WATER_DAMAGE_ID, scale);
    }

    public float getFoodSaturation() {
        return this.getEntityData().get(DATA_FOOD_SATURATION_ID);
    }

    public void setFoodSaturation(float foodSaturation) {
        this.getEntityData().set(DATA_FOOD_SATURATION_ID, foodSaturation);
    }

    public float getSwetScale() {
        return this.getEntityData().get(DATA_SWET_SCALE_ID);
    }

    public void setSwetScale(float scale) {
        this.getEntityData().set(DATA_SWET_SCALE_ID, scale);
        this.refreshDimensions();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AetherIISoundEvents.ENTITY_SWET_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AetherIISoundEvents.ENTITY_SWET_DEATH;
    }

    protected SoundEvent getSquishSound() {
        return AetherIISoundEvents.ENTITY_SWET_SQUISH;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("WaterDamageScale", this.getWaterDamage());
        output.putFloat("SwetScale", this.getSwetScale());
        output.putFloat("Saturation", this.getFoodSaturation());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setWaterDamage(input.getFloatOr("WaterDamageScale", 0.0F));
        this.setSwetScale(input.getFloatOr("SwetScale", 0.95F));
        this.setFoodSaturation(input.getFloatOr("Saturation", 0.0F));
    }

    public static class SwetMoveControl extends MoveControl {
        private final Swet owner;
        private float heading;
        private int cooldown;
        private boolean hunting;
        private boolean allowed;

        public SwetMoveControl(Swet owner) {
            super(owner);
            this.owner = owner;
            heading = owner.getYRot() * Mth.RAD_TO_DEG;
        }

        public void setDirection(float degrees, boolean attacking) {
            heading = degrees;
            hunting = attacking;
        }

        public void setCanJump(boolean safe) {
            allowed = safe;
        }

        public void setWantedMovement(double pace) {
            operation = Operation.MOVE_TO;
            speedModifier = pace;
        }

        @Override
        public void tick() {
            float turn = rotlerp(owner.getYRot(), heading, 90);
            owner.setYRot(turn);
            owner.setYBodyRot(turn);
            owner.setYHeadRot(turn);
            if (operation != Operation.MOVE_TO) {
                owner.setZza(0);
                return;
            }
            operation = Operation.WAIT;
            if (owner.onGround() && cooldown > 0) {
                cooldown--;
                owner.setSpeed(0);
                owner.setXxa(0);
                owner.setZza(0);
                return;
            }
            owner.setSpeed((float) (owner.getAttributeValue(Attributes.MOVEMENT_SPEED) * speedModifier));
            if (owner.onGround()) launch();
        }

        private void launch() {
            cooldown = owner.getJumpDelay() / (hunting ? 6 : 1);
            owner.getJumpControl().jump();
            owner.level().broadcastEntityEvent(owner, (byte) JUMP_EVENT);
            var rng = owner.getRandom();
            float pitch = 1 + 0.2f * (rng.nextFloat() - rng.nextFloat());
            owner.playSound(AetherIISoundEvents.ENTITY_SWET_JUMP, 1, 0.8f * pitch);
        }
    }

    public static class SwetRandomDirectionGoal extends Goal {
        private final Swet owner;
        private int duration;
        private float bearing;

        public SwetRandomDirectionGoal(Swet owner) {
            this.owner = owner;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (owner.getTarget() != null || !(owner.getMoveControl() instanceof SwetMoveControl)) return false;
            return owner.onGround() || owner.hasEffect(MobEffects.LEVITATION) || owner.isInWater();
        }

        @Override
        public void tick() {
            var control = (SwetMoveControl) owner.getMoveControl();
            // На границе блоков табличный синус меняет выбранный столбец (например, при 30°).
            float angle = control.heading * Mth.DEG_TO_RAD;
            var ahead = BlockPos.containing(owner.position().add(-2 * Math.sin(angle), 0, 2 * Math.cos(angle)));
            int floor = owner.level().getHeight(Heightmap.Types.WORLD_SURFACE, ahead.getX(), ahead.getZ());
            boolean safe = ahead.getY() - floor <= owner.getMaxFallDistance();
            if (!safe || --duration <= 0) {
                var rng = owner.getRandom();
                duration = adjustedTickDelay(rng.nextIntBetweenInclusive(40, 99));
                bearing = safe ? rng.nextInt(360) : bearing + 180;
            }
            control.setCanJump(safe);
            control.setDirection(bearing, false);
        }
    }

    public static class HuntGoal extends Goal {
        private final Swet swet;

        public HuntGoal(Swet swet) {
            this.swet = swet;
            this.setFlags(EnumSet.of(Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.swet.getTarget();
            if (target == null || !target.isAlive() || (target instanceof Player player && player.getAbilities().invulnerable)) {
                return false;
            } else {
                return this.swet.getMoveControl() instanceof SwetMoveControl && target instanceof Player player && this.swet.canLatch(player);
            }
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = this.swet.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            } else if (target instanceof Player player && player.getAbilities().invulnerable) {
                return false;
            } else {
                return target instanceof Player player && this.swet.canLatch(player);
            }
        }

        @Override
        public void tick() {
            if (this.swet.getMoveControl() instanceof SwetMoveControl swetMoveControl) {
                LivingEntity target = this.swet.getTarget();
                if (target != null) {
                    this.swet.lookAt(target, 10.0F, 10.0F);
                    swetMoveControl.setCanJump(true);
                    swetMoveControl.setDirection(this.swet.getYRot(), true);
                    if (this.swet.getBoundingBox().intersects(target.getBoundingBox())) {
                        if (target instanceof Player player) {
                            com.aetherteam.aetherii.attachment.player.SwetLatchAttachment attachment = player.getAttachedOrCreate(AetherIIDataAttachments.SWET_LATCH);
                            attachment.setPlayer(player);
                            attachment.latchSwet(this.swet);
                        }
                    }
                }
            }
        }
    }

    public static class SwetKeepOnJumpingGoal extends Goal {
        private final Swet owner;

        public SwetKeepOnJumpingGoal(Swet owner) {
            this.owner = owner;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (owner.isPassenger()) return false;
            return owner.getMoveControl() instanceof SwetMoveControl driver && driver.allowed;
        }

        @Override
        public void tick() {
            if (owner.getMoveControl() instanceof SwetMoveControl driver) driver.setWantedMovement(1);
        }
    }

    public record Overlay(Identifier left1, Identifier left2, Identifier right1, Identifier right2) {
        public static Overlay create(String name) {
            return new Overlay(
                    Identifier.fromNamespaceAndPath(AetherII.MODID, "overlay/swet/" + name + "_left_1"),
                    Identifier.fromNamespaceAndPath(AetherII.MODID, "overlay/swet/" + name + "_left_2"),
                    Identifier.fromNamespaceAndPath(AetherII.MODID, "overlay/swet/" + name + "_right_1"),
                    Identifier.fromNamespaceAndPath(AetherII.MODID, "overlay/swet/" + name + "_right_2"));
        }
    }
}
