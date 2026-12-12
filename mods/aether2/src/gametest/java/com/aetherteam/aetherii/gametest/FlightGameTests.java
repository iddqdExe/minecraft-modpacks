package com.aetherteam.aetherii.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.effect.AetherIIMobEffects;
import com.aetherteam.aetherii.entity.ai.controller.FlyingMoveControl;
import com.aetherteam.aetherii.entity.monster.Zephyr;
import com.aetherteam.aetherii.entity.passive.Aerwhale;
import com.aetherteam.aetherii.entity.passive.Insect;
import com.aetherteam.aetherii.entity.projectile.TempestThunderball;
import com.aetherteam.aetherii.entity.projectile.ZephyrWebbingBall;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import static com.aetherteam.aetherii.entity.AetherIIEntityTypes.*;

public class FlightGameTests {
    private static Vec3 sky(GameTestHelper h) {
        return Vec3.atCenterOf(h.absolutePos(new BlockPos(3, 5, 3)));
    }

    @GameTest
    public void collisionAndClearance(GameTestHelper h) {
        var world = h.getLevel();
        var flyer = ZEPHYR.create(world, EntitySpawnReason.COMMAND);
        var center = sky(h).add(-1, -2, 0);
        flyer.setPos(center);
        var step = new Vec3(1, 0, 0);
        for (var p : BlockPos.betweenClosed(flyer.getBoundingBox().move(step).inflate(1))) {
            h.assertTrue(world.getBlockState(p).isAir(), "Непустое место " + world.getBlockState(p) + " " + h.relativePos(p));
        }
        h.assertTrue(FlyingMoveControl.clear(flyer, step, true), "Свободный маршрут");
        var cell = flyer.blockPosition().east(2);
        for (var block : new net.minecraft.world.level.block.Block[]{Blocks.WATER, Blocks.LAVA,
                AetherIIBlocks.COLD_AERCLOUD, Blocks.STONE}) {
            world.setBlock(cell, block.defaultBlockState(), 2);
            h.assertTrue(!FlyingMoveControl.clear(flyer, step, true), "Пропущено препятствие " + block);
        }
        h.assertTrue(!FlyingMoveControl.clear(flyer, step.scale(5), false), "Пролёт через стену");
        var driver = flyer.getMoveControl();
        driver.setWantedPosition(center.x + 5, center.y, center.z, 1);
        driver.tick();
        h.assertTrue(!driver.hasWanted(), "Не остановился");
        world.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
        driver.setWantedPosition(center.x + 5, center.y, center.z, 1);
        for (int i = 0; i < 7 && flyer.getDeltaMovement().x == 0; i++) driver.tick();
        h.assertTrue(Math.abs(flyer.getDeltaMovement().x - 0.07) < 1e-6, "Импульс");
        h.succeed();
    }

    @GameTest
    public void whaleCourse(GameTestHelper h) {
        var world = h.getLevel();
        var whale = AERWHALE.create(world, EntitySpawnReason.COMMAND);
        var origin = sky(h);
        whale.setPos(origin);
        var goal = new Aerwhale.RandomFloatAroundGoal(whale);
        h.assertTrue(goal.canUse() && !goal.canContinueToUse(), "Запрос курса");
        whale.setHomeTo(whale.blockPosition(), 2);
        goal.start();
        h.assertTrue(!whale.getMoveControl().hasWanted(), "Покинул дом");
        whale.clearHome();
        goal.start();
        var delta = FlyingMoveControl.displacement(whale);
        h.assertTrue(Math.abs(delta.x) >= 32 && Math.abs(delta.x) <= 48 && Math.abs(delta.z) >= 32
                && Math.abs(delta.z) <= 48 && Math.abs(delta.y) <= 16, "Радиус " + delta);
        var driver = whale.getMoveControl();
        driver.setWantedPosition(origin.x + 60, origin.y, origin.z, 1);
        h.assertTrue(!goal.canUse(), "Дистанция 60");
        driver.setWantedPosition(origin.x + 61, origin.y, origin.z, 1);
        h.assertTrue(goal.canUse(), "Дистанция 61");
        h.assertTrue(whale.leashElasticDistance() == 10 && whale.leashSnapDistance() == 16, "Поводок кита");
        for (int n = 0; n < 20; n++) {
            int xp = whale.getBaseExperienceReward(world);
            h.assertTrue(xp >= 1 && xp <= 3, "Опыт кита");
        }
        h.succeed();
    }

    @GameTest
    public void shortFlights(GameTestHelper h) {
        var world = h.getLevel();
        var insect = GLITTERWING.create(world, EntitySpawnReason.COMMAND);
        insect.setPos(sky(h));
        var flight = new Insect.RandomFloatAroundGoal(insect);
        insect.setRest(true);
        h.assertTrue(!flight.canUse(), "Отдых");
        insect.setRest(false);
        h.assertTrue(flight.canUse() && !flight.canContinueToUse(), "Взлёт");
        flight.start();
        var flyer = ZEPHYR.create(world, EntitySpawnReason.COMMAND);
        flyer.setPos(sky(h));
        var goal = new Zephyr.RandomFloatAroundGoal(flyer);
        goal.start();
        var delta = FlyingMoveControl.displacement(flyer);
        h.assertTrue(Math.abs(delta.x) <= 16 && Math.abs(delta.y) <= 16 && Math.abs(delta.z) <= 16, "Полёт без цели");
        var target = PHYG.create(world, EntitySpawnReason.COMMAND);
        target.setPos(sky(h).add(0, -3, 0));
        flyer.setTarget(target);
        flyer.setBlowChargeTime(-40);
        flyer.setProjectileChargeTime(0);
        goal.start();
        var driver = flyer.getMoveControl();
        h.assertTrue(driver.getSpeedModifier() == 1.5 && Math.abs(driver.getWantedY() - target.getY()) <= 6, "Порыв");
        target.addEffect(new MobEffectInstance(AetherIIMobEffects.WEBBED, 60));
        goal.start();
        h.assertTrue(driver.getSpeedModifier() == 1 && Math.abs(driver.getWantedY() - target.getY()) <= 1
                && Math.abs(driver.getWantedX() - target.getX()) <= 6, "Паутина");
        h.succeed();
    }

    @GameTest
    public void flightLifetimeAndWater(GameTestHelper h) {
        var world = h.getLevel();
        var start = sky(h);
        var thunder = new TempestThunderball(TEMPEST_THUNDERBALL, world) {
            @Override public boolean isInWater() { return true; }
        };
        var web = new ZephyrWebbingBall(ZEPHYR_WEBBING_BALL, world) {
            @Override public boolean isInWater() { return true; }
        };
        for (var ball : new AbstractHurtingProjectile[]{thunder, web}) {
            ball.setPos(start);
            ball.setDeltaMovement(0.25, 0, 0);
            ball.accelerationPower = 0.125;
            ball.tick();
            h.assertTrue(ball.position().equals(start.add(0.25, 0, 0)), "Сдвиг при ускорении");
        }
        h.assertTrue(thunder.isRemoved() && !web.isRemoved() && Math.abs(web.getDeltaMovement().x - 0.3) < 1e-6, "Вода");
        for (var ball : new AbstractHurtingProjectile[]{TEMPEST_THUNDERBALL.create(world, EntitySpawnReason.COMMAND),
                ZEPHYR_WEBBING_BALL.create(world, EntitySpawnReason.COMMAND)}) {
            ball.setPos(start);
            var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
            ball.saveWithoutId(data);
            var tag = data.buildResult();
            tag.putInt("TicksInAir", 399);
            ball.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
            ball.tick();
            h.assertTrue(!ball.isRemoved(), "Не дожил до 400");
            ball.tick();
            h.assertTrue(ball.isRemoved(), "Жив на 401");
        }
        h.succeed();
    }

    @GameTest
    public void projectileImpact(GameTestHelper h) {
        var world = h.getLevel();
        var start = sky(h);
        world.setBlockAndUpdate(BlockPos.containing(start).east(), Blocks.STONE.defaultBlockState());
        for (var ball : new AbstractHurtingProjectile[]{ZEPHYR_WEBBING_BALL.create(world, EntitySpawnReason.COMMAND),
                TEMPEST_THUNDERBALL.create(world, EntitySpawnReason.COMMAND)}) {
            ball.setPos(start);
            ball.setDeltaMovement(1, 0, 0);
            ball.tick();
            h.assertTrue(ball.isRemoved(), "Промах по стене");
        }
        h.succeed();
    }
}
