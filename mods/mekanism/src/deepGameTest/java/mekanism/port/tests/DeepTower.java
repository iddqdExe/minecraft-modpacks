package mekanism.port.tests;

import mekanism.common.content.evaporation.EvaporationMultiblockData;
import mekanism.common.tile.machine.TileEntityResistiveHeater;
import mekanism.common.tile.multiblock.TileEntityThermalEvaporationController;
import mekanism.common.tile.transmitter.TileEntityThermodynamicConductor;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;

import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

final class DeepTower {
    static final BlockPos CONTROL = new BlockPos(2, 2, 3);
    static final BlockPos IN = new BlockPos(4, 2, 2);
    static final BlockPos OUT = new BlockPos(5, 2, 4);
    static final BlockPos HEATER = new BlockPos(3, 2, 0);
    static final BlockPos WALL = new BlockPos(2, 3, 2);

    private final GameTestHelper test;
    final TileEntityThermalEvaporationController controller;
    final TileEntityResistiveHeater heater;
    final TileEntityThermodynamicConductor conductor;

    DeepTower(GameTestHelper test) {
        this.test = test;
        // Башня 4×5×4 с открытым верхом и четырьмя пустыми углами.
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 5, 5, 5)) {
            boolean x = pos.getX() == 2 || pos.getX() == 5;
            boolean z = pos.getZ() == 2 || pos.getZ() == 5;
            if (pos.getY() > 1 && !x && !z || pos.getY() == 5 && x && z) continue;
            var block = pos.equals(CONTROL) ? THERMAL_EVAPORATION_CONTROLLER.value()
                    : pos.equals(IN) || pos.equals(OUT) ? THERMAL_EVAPORATION_VALVE.value() : THERMAL_EVAPORATION_BLOCK.value();
            test.setBlock(pos.immutable(), block);
        }
        controller = test.getBlockEntity(CONTROL, TileEntityThermalEvaporationController.class);
        heater = place(test, HEATER, RESISTIVE_HEATER.value(), TileEntityResistiveHeater.class);
        heater.setEnergyUsageFromPacket(25_000);
        test.setBlock(HEATER.south(), ULTIMATE_THERMODYNAMIC_CONDUCTOR.value());
        conductor = test.getBlockEntity(HEATER.south(), TileEntityThermodynamicConductor.class);
    }

    EvaporationMultiblockData data() {
        return controller.getMultiblock();
    }

    void formed() {
        test.assertTrue(data().isFormed() && controller.isMaster(), "Нет сформированной башни");
    }

    void heat() {
        charge(test, HEATER, WEST, 25_000);
    }

    static Storage<FluidVariant> fluid(GameTestHelper test, BlockPos pos, Direction dir) {
        return FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), dir);
    }

    void water(long mb) {
        fill(test, fluid(test, IN, NORTH), FluidVariant.of(Fluids.WATER), mb * 81);
        test.assertValueEqual(data().inputTank.amountAsLong(), mb, "Вода через клапан, mB");
    }

    void connect() {
        test.setBlock(OUT.east(), BASIC_MECHANICAL_PIPE.value());
        pull(test, OUT.east(), WEST);
    }
}
