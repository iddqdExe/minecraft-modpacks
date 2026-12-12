package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.client.particle.AetherIIParticleTypes;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.projectile.TempestThunderball;
import com.aetherteam.aetherii.entity.projectile.ZephyrWebbingBall;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ParticleChecks {
    static int ambientSounds;
    private static ParticleOptions watching;
    private static final List<Vec3> samples = new ArrayList<>();

    public static void observe(ParticleOptions type, double x, double y, double z) {
        if (watching == type) samples.add(new Vec3(x, y, z));
    }

    private static List<Vec3> capture(ParticleOptions type, int expected, Runnable action) {
        watching = type;
        try {
            action.run();
            if (samples.size() != expected) throw new AssertionError("Частицы " + type + " — " + samples);
            return List.copyOf(samples);
        } finally {
            samples.clear();
            watching = null;
        }
    }

    static void verify(Minecraft mc, BlockPos portal) {
        var world = mc.level;
        var block = AetherIIBlocks.AETHER_PORTAL;
        var state = world.getBlockState(portal);
        int before = ambientSounds;
        for (int roll : new int[]{0, 1}) {
            int seed = 0;
            while (RandomSource.create(seed).nextInt(100) != roll) seed++;
            var rng = RandomSource.create(seed);
            capture(AetherIIParticleTypes.AETHER_PORTAL, 4, () -> block.animateTick(state, world, portal, rng));
            if (ambientSounds != before + 1) throw new AssertionError("Частота фонового звука портала");
        }

        var start = Vec3.atCenterOf(portal.above(7));
        var thunder = new TempestThunderball(AetherIIEntityTypes.TEMPEST_THUNDERBALL, world);
        thunder.setPos(start);
        thunder.setDeltaMovement(0, 0, 0.25);
        var sparks = capture(ParticleTypes.ELECTRIC_SPARK, 5, thunder::tick);
        if (!sparks.getFirst().equals(thunder.position())) throw new AssertionError("Центр искр");

        var web = new ZephyrWebbingBall(AetherIIEntityTypes.ZEPHYR_WEBBING_BALL, world);
        web.setPos(start);
        web.setDeltaMovement(0, 0, 0.25);
        var cell = web.blockPosition();
        var previous = world.getBlockState(cell);
        if (!previous.isAir()) throw new AssertionError("Нет места для проверки воды");
        try {
            world.setBlock(cell, Blocks.WATER.defaultBlockState(), 2);
            var bubbles = capture(ParticleTypes.BUBBLE, 4, web::tick);
            if (!web.isInWater() || !bubbles.stream().allMatch(start.add(0, 0, 0.1875)::equals)) {
                throw new AssertionError("Пузырьки паутины");
            }
        } finally {
            world.setBlock(cell, previous, 2);
        }
        var flakes = capture(AetherIIParticleTypes.ZEPHYR_SNOWFLAKE, 1, web::tick);
        if (web.isInWater() || !flakes.getFirst().equals(web.position().add(0, 0.5, 0))) throw new AssertionError("След паутины");
    }
}
