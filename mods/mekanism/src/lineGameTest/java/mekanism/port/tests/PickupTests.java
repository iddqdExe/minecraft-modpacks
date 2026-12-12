package mekanism.port.tests;

import java.util.ArrayList;
import java.util.List;
import mekanism.common.block.states.IStateFluidLoggable;
import mekanism.common.registries.MekanismBlocks;
import mekanism.port.neo.transfer.fluid.FluidStacksResourceHandler;
import mekanism.port.neo.transfer.fluid.FluidUtil;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

public final class PickupTests {
    private static BlockPos watched;
    private static BlockPos refusing;
    private static int refusals;
    private static final List<SoundEvent> sounds = new ArrayList<>();

    public static boolean refuse(BlockPos pos) {
        if (!pos.equals(refusing)) return false;
        refusals++;
        return true;
    }

    public static void sound(BlockPos pos, SoundEvent sound) {
        if (pos.equals(watched)) sounds.add(sound);
    }

    @GameTest(structure = Rig.ROOM)
    public void pickupIsTransactional(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(Rig.A);
        var tank = new FluidStacksResourceHandler(1, 2_000);
        var pipe = MekanismBlocks.BASIC_MECHANICAL_PIPE.value();
        var wet = ((IStateFluidLoggable) pipe).setState(pipe.defaultBlockState(), Fluids.WATER);
        test.setBlock(Rig.A, wet);
        watched = pos;
        sounds.clear();
        try {
            var small = new FluidStacksResourceHandler(1, 999);
            try (var parent = Transaction.openRoot()) {
                test.assertTrue(FluidUtil.tryPickupFluid(small, null, world, pos, parent).isEmpty(), "Зачислено неполное ведро");
                parent.commit();
            }
            test.assertTrue(world.getBlockState(pos) == wet && sounds.isEmpty(), "Недостаточно места в баке");
            test.assertValueEqual(small.getAmountAsLong(0), 0L, "Частичное зачисление");
            try (var parent = Transaction.openRoot()) {
                test.assertValueEqual(FluidUtil.tryPickupFluid(tank, null, world, pos, parent).getAmount(), 1_000, "Первое ведро");
                test.assertTrue(FluidUtil.tryPickupFluid(tank, null, world, pos, parent).isEmpty(), "Двойной забор из трубы");
                test.assertValueEqual(tank.getAmountAsLong(0), 1_000L, "Объём до отката");
                test.assertTrue(sounds.isEmpty(), "Звук до подтверждения");
            }
            test.assertTrue(world.getBlockState(pos) == wet && sounds.isEmpty(), "Откат не восстановил трубу или проиграл звук");
            test.assertValueEqual(tank.getAmountAsLong(0), 0L, "Откат бака");
            try (var parent = Transaction.openRoot()) {
                try (var child = Transaction.open(parent)) {
                    test.assertTrue(!FluidUtil.tryPickupFluid(tank, null, world, pos, child).isEmpty(), "Забор до отмены дочерней операции");
                }
                test.assertTrue(!FluidUtil.tryPickupFluid(tank, null, world, pos, parent).isEmpty(), "Позиция осталась занятой");
                test.assertTrue(FluidUtil.tryPickupFluid(tank, null, world, pos, parent).isEmpty(), "Повтор перед commit");
                parent.commit();
            }
            test.assertTrue(world.getBlockState(pos).is(pipe) && world.getFluidState(pos).isEmpty(), "Труба не опустела");
            test.assertValueEqual(tank.getAmountAsLong(0), 1_000L, "Зачислено больше ведра");
            test.assertValueEqual(sounds, List.of(SoundEvents.BUCKET_FILL), "Один звук при подтверждении");

            test.setBlock(Rig.A, Blocks.WATER);
            refusing = pos;
            refusals = 0;
            try (var parent = Transaction.openRoot()) {
                test.assertTrue(FluidUtil.tryPickupFluid(tank, null, world, pos, parent).isEmpty(), "Блок отказал в заборе");
                parent.commit();
            }
            test.assertValueEqual(refusals, 1, "Отказ BucketPickup");
            test.assertTrue(world.getFluidState(pos).isSource(), "При отказе пропал источник");
            test.assertValueEqual(tank.getAmountAsLong(0), 1_000L, "Зачисление при отказе");
            test.assertValueEqual(sounds.size(), 1, "Звук при отказе");
            refusing = null;
            try (var parent = Transaction.openRoot()) {
                test.assertTrue(!FluidUtil.tryPickupFluid(tank, null, world, pos, parent).isEmpty(), "Повтор после отказа");
                parent.commit();
            }
            test.assertTrue(world.getFluidState(pos).isEmpty(), "Не забран источник");
            test.assertValueEqual(tank.getAmountAsLong(0), 2_000L, "Второе ведро из другого источника");
            test.assertValueEqual(sounds, List.of(SoundEvents.BUCKET_FILL, SoundEvents.BUCKET_FILL), "Звуки двух заборов");
        } finally {
            watched = refusing = null;
            sounds.clear();
        }
        test.succeed();
    }
}
