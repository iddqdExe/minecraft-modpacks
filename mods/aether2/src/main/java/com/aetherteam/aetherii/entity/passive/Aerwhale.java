package com.aetherteam.aetherii.entity.passive;

import com.aetherteam.aetherii.entity.ai.controller.FlyingMoveControl;
import com.aetherteam.aetherii.client.sound.AetherIISoundEvents;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

public class Aerwhale extends PathfinderMob {

    public static final List<Vec3> ENTITY_ATTACHMENT_POINT = ImmutableList.of(new Vec3(0.0, 0.5, 0.5));
    public static final List<Vec3> LEASHER_ATTACHMENT_POINT = ImmutableList.of(new Vec3(0.0, 0.5, 0.0));
    public static final List<Vec3> SHARED_QUAD_ATTACHMENT_POINTS = ImmutableList.of(
            new Vec3(-0.5, 0.5, 0.5), new Vec3(-0.5, 0.5, -0.5), new Vec3(0.5, 0.5, -0.5), new Vec3(0.5, 0.5, 0.5)
    );

    public Aerwhale(EntityType<? extends Aerwhale> type, Level level) {
        super(type, level);
        this.moveControl = new AerwhaleMoveControl(this, true);
        this.lookControl = new AerwhaleLookControl(this);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        var navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        return navigation;
    }

    @Override
    public void registerGoals() {
        this.goalSelector.addGoal(5, new Aerwhale.RandomFloatAroundGoal(this));
    }

    public static AttributeSupplier.Builder createMobAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.FLYING_SPEED, 0.2)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.CAMERA_DISTANCE, 8.0)
                .add(Attributes.STEP_HEIGHT, 0.4);
    }

    public static boolean checkAerwhaleSpawnRules(EntityType<? extends Aerwhale> aerwhale, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(Fluids.EMPTY)
                && level.getRawBrightness(pos, 0) > 8
                && level.canSeeSky(pos)
                && (reason != EntitySpawnReason.NATURAL || random.nextInt(40) == 0);
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public void travel(Vec3 vector) {
        float speed = (float)this.getAttributeValue(Attributes.FLYING_SPEED) * 5.0f / 3.0f;
        this.travelFlying(vector, speed, speed, speed);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        if (!level.isEmptyBlock(pos)) {
            return 0.0f;
        } else {
            var mutablepos = pos.mutable();
            for (int i = 0; i < 10; i++) {
                if (!level.isEmptyBlock(mutablepos.move(Direction.DOWN))) {
                    return 5.0f;
                }
            }
            return !level.isEmptyBlock(mutablepos.move(Direction.DOWN)) ? 10.0f : 5.0f;
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public float getVoicePitch() {
        return 1.0f;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 1200;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AetherIISoundEvents.ENTITY_AERWHALE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return AetherIISoundEvents.ENTITY_AERWHALE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AetherIISoundEvents.ENTITY_AERWHALE_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public int getBaseExperienceReward(ServerLevel level) {
        return getRandom().nextIntBetweenInclusive(1, 3);
    }

    @Override
    protected boolean shouldStayCloseToLeashHolder() {
        return false;
    }

    @Override
    public double leashElasticDistance() {
        return 10.0;
    }

    @Override
    public double leashSnapDistance() {
        return 16.0;
    }

    @Override
    public boolean supportQuadLeashAsHolder() {
        return true;
    }

    @Override
    public boolean supportQuadLeash() {
        return true;
    }

    @Override
    public Vec3 getLeashOffset() {
        Entity entity = (Entity) this;
        return new Vec3(0.0, entity.getEyeHeight(), 0);
    }

    @Override
    public Vec3[] getQuadLeashHolderOffsets() {
        return createQuadLeashOffsetsWithRotate(this, 0.0F, 0.35F, 0.35F, 0.5F);
    }

    public Vec3[] getQuadLeashOffsets() {
        return createQuadLeashOffsetsWithRotate(this, 0.0F, 0.35F, 0.35F, 0.7F);
    }

    private Vec3[] createQuadLeashOffsetsWithRotate(Entity entity, double zOffset, double z, double x, double y) {
        float f = entity.getBbWidth();
        double d0 = zOffset * (double) f;
        double d1 = z * (double) f;
        double d2 = x * (double) f;
        double d3 = y * (double) entity.getBbHeight();
        double lookAngleY = entity.getViewVector(1.0F).y;

        return new Vec3[]{new Vec3(-d2, d3 + lookAngleY, d1 + d0), new Vec3(-d2, d3 - lookAngleY, -d1 + d0), new Vec3(d2, d3 + lookAngleY, -d1 + d0), new Vec3(d2, d3 - lookAngleY, d1 + d0)};
    }

    @Override
    public void onElasticLeashPull() {
        super.onElasticLeashPull();
        this.getMoveControl().setWait();
    }

    @Override
    public boolean isFlyingVehicle() {
        return true;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    public static void faceMovementDirection(Mob mob) {
        faceMovementDirection(mob, mob.getDeltaMovement());
    }

    public static void faceMovementDirection(Mob mob, Vec3 motion) {
        float xRotTarget = Mth.clamp(Mth.wrapDegrees(-((float)Mth.atan2(motion.y, Math.hypot(motion.x, motion.z))) * Mth.RAD_TO_DEG), -90.0F, 90.0F);
        float xRot = mob.getXRot();
        mob.setXRot(Mth.approachDegrees(xRot, xRotTarget, 2F));

        float yRotTarget = Mth.wrapDegrees(-((float)Mth.atan2(motion.x, motion.z)) * Mth.RAD_TO_DEG - 90.0F);
        float yRot = mob.getYRot();
        mob.setYRot(Mth.approachDegrees(yRot, yRotTarget, 5F));
        mob.yHeadRot = mob.yBodyRot = mob.getYRot();
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new AerwhaleBodyRotationControl(this);
    }

    public static class AerwhaleBodyRotationControl extends BodyRotationControl {
        private final Mob whale;

        public AerwhaleBodyRotationControl(Mob whale) {
            super(whale);
            this.whale = whale;
        }

        @Override
        public void clientTick() {
            this.whale.yHeadRot = this.whale.yBodyRot = this.whale.getYRot() + 90.0f;
            super.clientTick();
        }
    }

    public static class RandomFloatAroundGoal extends Goal {
        private final Mob flyer;
        private final int proximity;

        public RandomFloatAroundGoal(Mob whale) {
            this(whale, 0);
        }

        public RandomFloatAroundGoal(Mob whale, int distanceToBlocks) {
            flyer = whale;
            proximity = distanceToBlocks;
            setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return FlyingMoveControl.needsCourse(flyer);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            var point = getSuitableFlyToPosition(flyer, proximity);
            if (point != null) flyer.getMoveControl().setWantedPosition(point.x, point.y, point.z, 1);
        }

        @Nullable
        public static Vec3 getSuitableFlyToPosition(Mob whale, int distance) {
            for (int attempt = 1; attempt <= 64; attempt++) {
                Vec3 target = sample(whale);
                if (whale.hasHome() && !whale.isWithinHome(target)) continue;
                if (distance <= 0 || nearSurface(whale.level(), BlockPos.containing(target), distance)) return target;
                // В исходном поведении запасная точка выбирается только после отказа по высоте.
                if (attempt == 64) return sample(whale);
            }
            return null;
        }

        private static boolean nearSurface(Level world, BlockPos center, int range) {
            if (!world.getBlockState(center).isAir()) return false;
            for (int radius = 1; radius < range; radius++) {
                for (var side : Direction.values()) {
                    if (!world.getBlockState(center.relative(side, radius)).isAir()) return true;
                }
            }
            return false;
        }

        private static Vec3 sample(Mob whale) {
            var delta = Vec3.ZERO.offsetRandom(whale.getRandom(), 32);
            var world = whale.level();
            double y = Math.clamp(whale.getY() + delta.y, world.getMinY(), world.getMaxY());
            return new Vec3(whale.getX() + extend(delta.x), y, whale.getZ() + extend(delta.z));
        }

        private static float extend(double offset) {
            return (float) offset + (offset < 0 ? -32 : 32);
        }
    }

    public static class AerwhaleMoveControl extends MoveControl<Mob> {
        private final boolean careful;

        public AerwhaleMoveControl(Mob whale, boolean careful) {
            super(whale);
            this.careful = careful;
        }

        @Override
        public void tick() {
            if (!hasWanted()) return;
            var course = new Vec3(wantedX, wantedY, wantedZ).subtract(mob.position());
            if (!FlyingMoveControl.clear(mob, course, careful)) {
                setWait();
                return;
            }
            double thrust = 0.05 * mob.getAttributeValue(Attributes.FLYING_SPEED);
            mob.setDeltaMovement(mob.getDeltaMovement().add(course.normalize().scale(thrust)));
            Aerwhale.faceMovementDirection(mob, course);
        }
    }

    public static class AerwhaleLookControl extends LookControl {
        public AerwhaleLookControl(Mob whale) {
            super(whale);
        }

        @Override
        public void tick() {
            Aerwhale.faceMovementDirection(this.mob);
        }
    }
}
