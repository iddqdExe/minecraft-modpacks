package mekanism.port.storage;

import java.util.Objects;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.multiblock.TileEntityDynamicTank;
import mekanism.common.tile.multiblock.TileEntityInductionCasing;
import mekanism.common.tile.multiblock.TileEntityInductionCell;
import mekanism.common.tile.multiblock.TileEntityInductionPort;
import mekanism.port.bridge.ChemicalBridge;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.port.storage.DriveTests.POS;
import static mekanism.port.storage.StorageRoom.ROOM;

public class MultiblockTests {
    private static final BlockPos PORT = POS.offset(2, 2, 0);
    private static final BlockPos CORNER = POS.offset(4, 4, 4);

    static void shell(GameTestHelper test, BlockPos start, Block wall, Block port) {
        for (var pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(4, 4, 4))) {
            if (pos.getX() == 0 || pos.getX() == 4 || pos.getY() == 0 || pos.getY() == 4 ||
                    pos.getZ() == 0 || pos.getZ() == 4) {
                test.setBlock(start.offset(pos), pos.getX() == 2 && pos.getY() == 2 && pos.getZ() == 0 ? port : wall);
            }
        }
    }

    @GameTest(structure = ROOM, maxTicks = 400)
    public void tankRebuild(GameTestHelper test) {
        var world = test.getLevel();
        var valve = test.absolutePos(PORT);
        var water = FluidVariant.of(Fluids.WATER);
        var oxygen = ChemicalResource.of(world.registryAccess().getOrThrow(ChemicalIds.OXYGEN));
        shell(test, POS, DYNAMIC_TANK.value(), DYNAMIC_VALVE.value());
        var casing = test.getBlockEntity(POS, TileEntityDynamicTank.class);
        test.startSequence()
            .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Сборка бака"))
            .thenExecute(() -> {
                var tank = casing.getMultiblock();
                test.assertValueEqual(tank.getTankCapacity(), 2_000_000_000L, "125 блоков бака");
                var fluid = Objects.requireNonNull(FluidStorage.SIDED.find(world, valve, Direction.NORTH));
                var gas = Objects.requireNonNull(ChemicalBridge.toFabric(Capabilities.CHEMICAL.block().getCapability(world, valve, Direction.NORTH)));
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(fluid.insert(water, 81_001, tx), 81_000L, "Целое ведро");
                    test.assertValueEqual(gas.insert(oxygen, 40, tx), 0L, "Смешивание с водой");
                    tx.commit();
                }
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(fluid.extract(water, 81, tx), 81L, "Пробное извлечение");
                }
                test.assertValueEqual(tank.getFluidTank().amountAsLong(), 1_000L, "Откат");
                test.setBlock(CORNER, Blocks.AIR);
            })
            .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Бак без угла"))
            .thenExecute(() -> {
                var fluid = FluidStorage.SIDED.find(world, valve, Direction.NORTH);
                try (var tx = Transaction.openOuter()) {
                    test.assertTrue(fluid == null || fluid.extract(water, 81_000, tx) == 0, "Работает разобранный бак");
                }
                test.setBlock(CORNER, DYNAMIC_TANK.value());
            })
            .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Повторная сборка бака"))
            .thenExecute(() -> {
                var fluid = Objects.requireNonNull(FluidStorage.SIDED.find(world, valve, Direction.NORTH));
                var gas = Objects.requireNonNull(ChemicalBridge.toFabric(Capabilities.CHEMICAL.block().getCapability(world, valve, Direction.NORTH)));
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(fluid.extract(water, 162_000, tx), 81_000L, "Баланс воды после ремонта");
                    test.assertValueEqual(gas.insert(oxygen, 7_003, tx), 7_003L, "Приём кислорода");
                    test.assertValueEqual(fluid.insert(water, 81_000, tx), 0L, "Смешивание с газом");
                    tx.commit();
                }
                test.setBlock(CORNER, Blocks.AIR);
            })
            .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Бак газа без угла"))
            .thenExecute(() -> test.setBlock(CORNER, DYNAMIC_TANK.value()))
            .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Сборка бака газа"))
            .thenExecute(() -> {
                var tank = casing.getMultiblock();
                test.assertTrue(tank.getFluidTank().isEmpty(), "Вернулась вода");
                test.assertValueEqual(tank.getChemicalTank().resource(), oxygen, "Тип химиката");
                test.assertValueEqual(tank.getChemicalTank().amountAsLong(), 7_003L, "Баланс кислорода");
            }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 400)
    public void matrixRebuild(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(PORT);
        var cellPos = POS.offset(2, 2, 2);
        test.setBlock(cellPos, BASIC_INDUCTION_CELL.value());
        test.setBlock(cellPos.east(), BASIC_INDUCTION_PROVIDER.value());
        var cell = test.getBlockEntity(cellPos, TileEntityInductionCell.class);
        cell.energyContainer().setEnergy(3_000_000_000L, null);
        shell(test, POS, INDUCTION_CASING.value(), INDUCTION_PORT.value());
        var casing = test.getBlockEntity(POS, TileEntityInductionCasing.class);
        test.startSequence()
            .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Сборка матрицы"))
            .thenExecute(() -> {
                var matrix = casing.getMultiblock();
                test.assertValueEqual(matrix.getStorageCap(), 8_000_000_000L, "Ёмкость ячейки");
                test.assertValueEqual(matrix.getTransferCap(), 256_000L, "Предел провайдера");
                test.assertValueEqual(matrix.getEnergy(), 3_000_000_000L, "Начальная энергия");
                var input = Objects.requireNonNull(EnergyStorage.SIDED.find(world, pos, Direction.NORTH));
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(input.insert(900_000, tx), 256_000L, "Лимит за тик");
                    test.assertValueEqual(input.insert(1, tx), 0L, "Повтор в том же тике");
                }
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(input.insert(256_001, tx), 256_000L, "После отмены лимит восстановлен");
                    tx.commit();
                }
                test.setBlock(CORNER, Blocks.AIR);
            })
            .thenWaitUntil(() -> test.assertFalse(casing.getMultiblock().isFormed(), "Матрица без угла"))
            .thenExecute(() -> {
                test.assertValueEqual(cell.energyContainer().getAmountAsLong(), 3_000_256_000L, "Запись очереди в ячейку");
                var input = EnergyStorage.SIDED.find(world, pos, Direction.NORTH);
                try (var tx = Transaction.openOuter()) {
                    test.assertTrue(input == null || input.insert(1, tx) == 0, "Приём в разобранную матрицу");
                }
                test.setBlock(CORNER, INDUCTION_CASING.value());
            })
            .thenWaitUntil(() -> test.assertTrue(casing.getMultiblock().isFormed(), "Повторная сборка матрицы"))
            .thenExecute(() -> {
                test.assertValueEqual(casing.getMultiblock().getEnergy(), 3_000_256_000L, "Энергия после ремонта");
                test.getBlockEntity(PORT, TileEntityInductionPort.class).setActive(true);
                test.setBlock(PORT.north(), BASIC_ENERGY_CUBE.value());
                var cube = test.getBlockEntity(PORT.north(), TileEntityEnergyCube.class);
                cube.applyComponentsFromItemStack(new ItemStack(BASIC_ENERGY_CUBE.value()));
                var side = RelativeSide.fromDirections(cube.getDirection(), Direction.SOUTH);
                cube.getConfig().getConfig(TransmissionType.ENERGY).setDataType(DataType.INPUT, side);
                cube.getConfig().sideChanged(TransmissionType.ENERGY, side);
            })
            .thenWaitUntil(() -> {
                var sink = EnergyStorage.SIDED.find(world, pos.north(), Direction.SOUTH);
                test.assertTrue(sink != null, "Не подключён вход энергоячейки");
                test.assertTrue(sink.getAmount() > 0, "Нет выдачи из выходного порта");
                test.assertValueEqual(sink.getAmount() + casing.getMultiblock().getEnergy(), 3_000_256_000L, "Баланс выдачи");
            }).thenSucceed();
    }
}
