package com.aetherteam.aetherii.entity.projectile;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;
import java.util.function.Predicate;

enum SkyBallFlight {
    WEB, THUNDER;

    @SuppressWarnings("deprecation")
    void advance(AbstractHurtingProjectile ball, int age, float drag, ParticleOptions particles,
                 Predicate<Entity> hits, Consumer<HitResult> impact, Runnable contact) {
        var world = ball.level();
        if (!world.isClientSide()) {
            if (age > 400) ball.discard();
            var owner = ball.getOwner();
            if ((owner != null && !owner.isAlive()) || !world.hasChunkAt(ball.blockPosition())) {
                ball.discard();
                return;
            }
        }
        var result = ProjectileUtil.getHitResultOnMoveVector(ball, hits);
        if (result.getType() != HitResult.Type.MISS) impact.accept(result);
        contact.run();

        // В Эфире импульс влияет на следующий шаг. На этом шаге летим со старой скоростью.
        var motion = ball.getDeltaMovement();
        var end = ball.position().add(motion);
        ProjectileUtil.rotateTowardsMovement(ball, 0.2f);
        if (ball.isInWater()) {
            if (this == THUNDER) ball.discard();
            else {
                bubbles(ball, end, motion);
                drag = 0.8f;
            }
        }
        var thrust = motion.normalize().scale(ball.accelerationPower);
        ball.setDeltaMovement(thrust.add(motion).scale(drag));
        if (world.isClientSide()) trail(ball, particles, end);
        ball.setPos(end);
    }

    private static void bubbles(Entity ball, Vec3 end, Vec3 motion) {
        var origin = end.subtract(motion.scale(0.25));
        for (int n = 0; n < 4; n++) {
            ball.level().addParticle(ParticleTypes.BUBBLE, origin.x, origin.y, origin.z, motion.x, motion.y, motion.z);
        }
    }

    private void trail(Entity ball, ParticleOptions effect, Vec3 end) {
        var world = ball.level();
        if (this == WEB) {
            world.addParticle(effect, end.x, end.y + 0.5, end.z, 0, 0, 0);
            return;
        }
        world.addParticle(effect, end.x, end.y, end.z, 0, 0, 0);
        var random = ball.getRandom();
        for (int corner = 0; corner < 4; corner++) {
            int dx = corner == 0 || corner == 3 ? -1 : 1;
            int dz = corner % 2 == 0 ? -1 : 1;
            world.addParticle(effect, end.x + dx * random.nextFloat(), end.y + random.nextFloat() - 0.1,
                    end.z + dz * random.nextFloat(), 0, 0, 0);
        }
    }
}
