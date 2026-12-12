package com.aetherteam.aetherii.entity.ai.controller;

import com.aetherteam.aetherii.AetherIITags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

public class FlyingMoveControl extends MoveControl<Mob> {
    private int pause;

    public FlyingMoveControl(Mob mob) {
        super(mob);
    }

    @Override
    public void tick() {
        if (!hasWanted() || pause-- > 0) return;
        pause = mob.getRandom().nextIntBetweenInclusive(1, 5);
        var step = displacement(mob).normalize();
        if (clear(mob, step, true)) mob.setDeltaMovement(mob.getDeltaMovement().add(step.scale(0.07)));
        else setWait();
    }

    public static Vec3 displacement(Mob flyer) {
        var order = flyer.getMoveControl();
        return new Vec3(order.getWantedX(), order.getWantedY(), order.getWantedZ()).subtract(flyer.position());
    }

    public static boolean needsCourse(Mob flyer) {
        if (!flyer.getMoveControl().hasWanted()) return true;
        double distance = displacement(flyer).lengthSqr();
        return distance < 1 || distance > 3600;
    }

    public static boolean clear(Mob flyer, Vec3 step, boolean cautious) {
        var from = flyer.position();
        var to = from.add(step);
        var start = flyer.getBoundingBox();
        var end = start.move(step);
        var world = flyer.level();
        boolean outsideCloud = !world.getBlockState(flyer.blockPosition()).is(AetherIITags.Blocks.AERCLOUDS);
        if (cautious) {
            for (var cell : BlockPos.betweenClosed(end.inflate(1))) {
                var state = world.getBlockState(cell);
                if (state.isAir()) continue;
                if (outsideCloud && state.is(AetherIITags.Blocks.AERCLOUDS)) return false;
                var fluid = world.getFluidState(cell);
                if (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA)) return false;
                if (!state.getCollisionShape(world, cell).isEmpty()) return false;
            }
        }

        return BlockGetter.forEachBlockIntersectedBetween(from, to, end, (cell, index) -> {
            if (start.intersects(cell)) return true;
            var state = world.getBlockState(cell);
            if (state.isAir()) return true;
            if (cautious) {
                var fluid = world.getFluidState(cell);
                if (!fluid.isEmpty() && flyer.collidedWithFluid(fluid, cell, from, to)) {
                    if (fluid.is(FluidTags.WATER)) return flyer.isInWater();
                    if (fluid.is(FluidTags.LAVA)) return flyer.isInLava();
                }
                if (outsideCloud && state.is(AetherIITags.Blocks.AERCLOUDS)) return false;
            }
            var shape = state.getCollisionShape(world, cell);
            return shape.isEmpty() || !flyer.collidedWithShapeMovingFrom(from, to, shape.move(new Vec3(cell)).toAabbs());
        });
    }
}
