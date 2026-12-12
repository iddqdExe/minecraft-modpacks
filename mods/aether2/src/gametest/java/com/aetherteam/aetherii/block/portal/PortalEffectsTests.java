package com.aetherteam.aetherii.block.portal;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDimensions;
import com.aetherteam.aetherii.world.AetherIIPoi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.stream.Collectors;

public class PortalEffectsTests {
    private record Frame(ServerLevel world, BlockPos corner, Direction along, int width, int height) {
        void open(GameTestHelper h) {
            for (int x = -1; x <= width; x++) {
                for (int y = -1; y <= height; y++) {
                    var cell = corner.relative(along, x).above(y);
                    boolean rim = x == -1 || x == width || y == -1 || y == height;
                    world.setBlock(cell, (rim ? Blocks.GLOWSTONE : Blocks.AIR).defaultBlockState(), 2);
                }
            }
            world.setBlockAndUpdate(corner, Blocks.WATER.defaultBlockState());
            setWall(false);
            check(h);
        }

        void setWall(boolean present) {
            var side = along == Direction.EAST ? Direction.SOUTH : Direction.EAST;
            var state = (present ? Blocks.STONE : Blocks.AIR).defaultBlockState();
            for (int i = 0; i < width; i++) {
                for (int j = 0; j < height; j++) {
                    world.setBlock(corner.relative(side).relative(along, i).above(j), state, 2);
                }
            }
        }

        void check(GameTestHelper h) {
            var axis = along.getAxis();
            h.assertTrue(AetherPortalShape.findAnyShape(world, corner, axis).isComplete()
                    && world.getBlockState(corner).getValue(AetherPortalBlock.AXIS) == axis, "Проём " + this);
        }

        Set<BlockPos> portals() {
            return world.getPoiManager().getInSquare(p -> p.is(AetherIIPoi.AETHER_PORTAL), corner, 128,
                    PoiManager.Occupancy.ANY).map(PoiRecord::getPos).collect(Collectors.toSet());
        }

        Vec3 point(double across, double up, double normal) {
            var base = Vec3.atLowerCornerOf(corner);
            return along == Direction.EAST ? base.add(across, up, normal) : base.add(normal, up, across);
        }
    }

    @GameTest
    public void perpendicularTravel(GameTestHelper h) {
        var world = h.getLevel();
        var isles = world.getServer().getLevel(AetherIIDimensions.AETHER_HOLY_ISLES_LEVEL);
        var bottom = h.absolutePos(new BlockPos(2, 2, 3)).above(160);
        var x = new Frame(world, bottom, Direction.EAST, 2, 3);
        var z = new Frame(isles, bottom.above(64).east(3), Direction.SOUTH, 3, 4);
        var farther = new Frame(isles, z.corner.west(16), Direction.EAST, 2, 3);
        int cx = z.corner.getX() >> 4;
        int cz = z.corner.getZ() >> 4;
        boolean forced = isles.setChunkForced(cx, cz, true);
        x.open(h);
        farther.open(h);
        z.open(h);
        // Записи POI добавляются в очереди сервера. Соседние тесты к этому времени уже разобрали рамки.
        h.runAfterDelay(5, () -> {
            var home = x.portals();
            var away = z.portals();
            h.assertTrue(home.contains(x.corner) && away.contains(z.corner) && away.contains(farther.corner),
                    "Готовые порталы не попали в индекс");
            try {
                for (boolean wall : new boolean[]{false, true}) {
                    travel(h, x, z, wall);
                    travel(h, z, x, wall);
                }
            } finally {
                if (forced) isles.setChunkForced(cx, cz, false);
            }
            h.runAfterDelay(2, () -> {
                h.assertTrue(home.equals(x.portals()) && away.equals(z.portals()), "Изменился набор порталов");
                for (var frame : new Frame[]{x, z, farther}) frame.check(h);
                h.succeed();
            });
        });
    }

    private static void travel(GameTestHelper h, Frame from, Frame to, boolean wall) {
        // Получаем результат синхронно, до индексации сущностей чанка назначения.
        // У живых существ игра обнуляет сдвиг по нормали. Падающий блок сохраняет все три координаты.
        var visitor = new FallingBlockEntity(EntityTypes.FALLING_BLOCK, from.world) {
            Entity arrival;

            @Override
            public Entity teleport(TeleportTransition transition) {
                arrival = super.teleport(transition);
                return arrival;
            }
        };
        // Четверть свободной ширины и 3/8 свободной высоты. Выход на один блок шире и выше
        // (в обратную сторону уже и ниже), поэтому при переходе прибавляются эти же доли блока.
        double half = visitor.getBbWidth() / 2.0;
        double along = half + (from.width - 2 * half) / 4;
        double up = (from.height - (double) visitor.getBbHeight()) * 0.375;
        var start = from.point(along, up, 0.7);
        int change = to.width - from.width;
        var expected = to.point(along + change * 0.25, up + change * 0.375, wall ? 1 - half : 0.7);
        if (wall) to.setWall(true);
        visitor.snapTo(start.x, start.y, start.z, -35, 17);
        visitor.setDeltaMovement(0.25, -0.125, 0.375);
        h.assertTrue(from.world.addFreshEntity(visitor), "Не удалось создать посетителя");
        visitor.applyEffectsFromBlocks(start, start);
        h.assertTrue(visitor.portalProcess != null, "Не зарегистрирован контакт с порталом " + start);
        visitor.baseTick();
        var arrived = visitor.arrival;
        h.assertTrue(visitor.isRemoved() && arrived != null && arrived.level() == to.world
                        && arrived.getUUID().equals(visitor.getUUID()) && arrived.isOnPortalCooldown(),
                "Нет перехода из " + from + ", удалён=" + visitor.isRemoved() + ", прибыл=" + arrived
                        + ", задержка=" + (arrived == null ? -1 : arrived.getPortalCooldown()));
        h.assertTrue(arrived.position().distanceTo(expected) < 1e-5 && to.world.noCollision(arrived),
                "Выход " + to.along + ", стена=" + wall + ", ожидалось " + expected + ", получено " + arrived.position());
        h.assertTrue(arrived.getYRot() == 55 && arrived.getXRot() == 17
                && arrived.getDeltaMovement().equals(new Vec3(0.375, -0.125, -0.25)), "Поворот или скорость");
        arrived.discard();
        if (wall) to.setWall(false);
    }

    @GameTest
    public void normalAndRotation(GameTestHelper h) {
        var rng = RandomSource.create(7);
        var portal = AetherIIBlocks.AETHER_PORTAL;
        for (var axis : Direction.Plane.HORIZONTAL.stream().map(Direction::getAxis).distinct().toList()) {
            int[] sides = new int[2];
            AetherPortalBlock.emit(BlockPos.ZERO, axis, rng, (point, motion) -> {
                double offset = point.get(axis) - 0.5;
                h.assertTrue(Math.abs(offset) == 0.25 && offset * motion.get(axis) >= 0, "Нормаль " + axis);
                h.assertTrue(Math.abs(motion.y) <= 0.25 && point.y >= 0 && point.y < 1, "Разброс");
                sides[offset < 0 ? 0 : 1]++;
            });
            h.assertTrue(sides[0] + sides[1] == 4, "Число частиц");
            var state = portal.defaultBlockState().setValue(AetherPortalBlock.AXIS, axis);
            h.assertTrue(state.rotate(Rotation.CLOCKWISE_90) == state.cycle(AetherPortalBlock.AXIS)
                    && state.rotate(Rotation.CLOCKWISE_180) == state, "Поворот рамки");
        }
        h.assertTrue(portal.getPortalTransitionTime(h.getLevel(), h.makeMockPlayer(GameType.CREATIVE)) >= 1, "Задержка");
        h.succeed();
    }
}
