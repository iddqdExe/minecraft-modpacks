package mekanism.port.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import mekanism.api.AutomationType;
import mekanism.api.security.SecurityMode;
import mekanism.common.component.FrequencyAware;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.TileEntityQuantumEntangloporter;
import mekanism.common.tile.multiblock.TileEntityDynamicTank;
import mekanism.common.tile.multiblock.TileEntityInductionCasing;
import mekanism.common.tile.multiblock.TileEntityInductionCell;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import mekanism.port.neo.transfer.fluid.FluidResource;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;

import static mekanism.common.lib.frequency.FrequencyTypes.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.port.storage.DriveTests.*;
import static mekanism.port.storage.DriveTests.Samples.*;

public class WorldTests {
    private static final long LARGE = 4_294_967_297L;

    @GameTest(structure = StorageRoom.ROOM, maxTicks = 400)
    public void savedStorage(GameTestHelper test) throws IOException {
        var world = test.getLevel();
        var marker = Path.of("checkpoints", "storage.txt");
        var revision = System.getProperty("mekanism.test.head");
        test.assertTrue(Path.of("").toAbsolutePath().normalize().endsWith(Path.of("build", "gametest", "storage-world")),
                "Для save/resume нужен отдельный мир");
        if ("save".equals(System.getProperty("mekanism.test.checkpoint"))) {
            Files.createDirectories(marker.getParent());
            Files.deleteIfExists(marker);
            var owner = UUID.randomUUID();
            var array = array(test, owner, 0);
            array.getDriveSlots().get(7).setContents(ItemResource.of(MekanismItems.SUPERMASSIVE_QIO_DRIVE.value()), 1, null);
            var frequency = array.getQIOFrequency();
            store(test, frequency, A, LARGE);
            store(test, frequency, B, 17);
            var pos = array.getBlockPos();
            world.setBlockAndUpdate(pos.east(), Blocks.BARREL.defaultBlockState());
            var barrel = (BarrelBlockEntity) world.getBlockEntity(pos.east());
            barrel.setItem(0, PersonalTests.chest(owner));
            var portable = new ItemStack(MekanismItems.PORTABLE_QIO_DASHBOARD.value());
            portable.set(MekanismDataComponents.OWNER.get(), owner);
            portable.set(MekanismDataComponents.QIO_FREQUENCY.get(), new FrequencyAware<>(frequency));
            barrel.setItem(1, portable);
            var quantum = RoutingTests.quantum(test, POS.south(), owner);
            quantum.setFrequency(INVENTORY, new FrequencyIdentity("Запас", SecurityMode.PRIVATE, owner), owner);
            quantum.getFreq().getInventorySlots().getFirst().setContents(B, 31, null);
            var tankPos = POS.above(2);
            var matrixPos = tankPos.east(6);
            MultiblockTests.shell(test, tankPos, DYNAMIC_TANK.value(), DYNAMIC_VALVE.value());
            var cellPos = matrixPos.offset(2, 2, 2);
            test.setBlock(cellPos, BASIC_INDUCTION_CELL.value());
            test.setBlock(cellPos.east(), BASIC_INDUCTION_PROVIDER.value());
            test.getBlockEntity(cellPos, TileEntityInductionCell.class).energyContainer().setEnergy(3_100_000_000L, null);
            MultiblockTests.shell(test, matrixPos, INDUCTION_CASING.value(), INDUCTION_PORT.value());
            var tank = test.getBlockEntity(tankPos, TileEntityDynamicTank.class);
            var matrix = test.getBlockEntity(matrixPos, TileEntityInductionCasing.class);
            test.startSequence().thenWaitUntil(() -> {
                test.assertTrue(tank.getMultiblock().isFormed() && matrix.getMultiblock().isFormed(), "Сборка перед записью");
            }).thenExecute(() -> {
                try (var tx = Transaction.openRoot()) {
                    var fluid = tank.getMultiblock().getFluidTank();
                    test.assertValueEqual(fluid.insert(FluidResource.of(Fluids.WATER), 12_345, tx, AutomationType.EXTERNAL),
                            12_345, "Вода перед записью");
                    tx.commit();
                }
            }).thenExecuteAfter(8, () -> {
                test.assertValueEqual(matrix.getMultiblock().getEnergy(), 3_100_000_000L, "Энергия перед записью");
                world.getServer().saveEverything(true, true, true);
                try {
                    // Все UUID, компоненты и количества вторая JVM должна получить из мира.
                    Files.write(marker, List.of(revision, Long.toString(pos.asLong())));
                } catch (IOException e) {
                    throw test.assertionException(e.toString());
                }
            }).thenSucceed();
            return;
        }

        var lines = Files.readAllLines(marker);
        test.assertValueEqual(lines.getFirst(), revision, "HEAD сохранения");
        var pos = BlockPos.of(Long.parseLong(lines.getLast()));
        force(test, pos, true);
        var array = (TileEntityQIODriveArray) world.getBlockEntity(pos);
        var quantum = (TileEntityQuantumEntangloporter) world.getBlockEntity(pos.south());
        var barrel = (BarrelBlockEntity) world.getBlockEntity(pos.east());
        var tank = (TileEntityDynamicTank) world.getBlockEntity(pos.above(2));
        var matrix = (TileEntityInductionCasing) world.getBlockEntity(pos.above(2).east(6));
        test.assertTrue(array != null && quantum != null && barrel != null && tank != null && matrix != null,
                "Нет блоков сохранённого стенда " + pos);
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(tank.getMultiblock().isFormed() && matrix.getMultiblock().isFormed(), "Сборка после чтения");
            test.assertTrue(array.getQIOFrequency() != null && array.getQIOFrequency().isValid(), "Активация частоты дисков");
            test.assertTrue(quantum.hasFrequency(), "Активация частоты обмена");
        }).thenExecute(() -> {
            var owner = array.getOwnerUUID();
            var frequency = array.getQIOFrequency();
            test.assertTrue(owner != null && frequency.ownerMatches(owner), "Владелец");
            test.assertValueEqual(frequency.getSecurity(), SecurityMode.PRIVATE, "Приватная сеть");
            test.assertValueEqual(frequency.getTotalItemCountCapacity(), 16_000_000_000L, "Ёмкость большого диска");
            test.assertValueEqual(frequency.getStored(A), LARGE, "Количество больше 32 бит");
            test.assertValueEqual(frequency.getStored(B), 17L, "Второй тип");
            test.assertValueEqual(frequency.getTotalItemTypes(false), 2, "Типы предметов");
            var portable = barrel.getItem(1).get(MekanismDataComponents.QIO_FREQUENCY.get());
            test.assertTrue(portable != null && portable.frequency().orElse(null) == frequency, "Привязка переносной панели");
            PersonalTests.checkChest(test, barrel.getItem(0));
            var slot = quantum.getFreq().getInventorySlots().getFirst();
            test.assertTrue(slot.resource().equals(B) && slot.amountAsLong() == 31, "Предметы частоты обмена");
            try (var tx = Transaction.openRoot()) {
                test.assertValueEqual(frequency.massExtract(A, LARGE + 1, tx), LARGE, "Изъятие после перезапуска");
                tx.commit();
            }
            test.assertValueEqual(frequency.getTotalItemCount(), 17L, "Остаток после перезапуска");
            test.assertValueEqual(matrix.getMultiblock().getEnergy(), 3_100_000_000L, "Энергия после чтения");
            test.assertValueEqual(tank.getMultiblock().getFluidTank().resource(), FluidResource.of(Fluids.WATER), "Тип жидкости");
            test.assertValueEqual(tank.getMultiblock().getFluidTank().amountAsLong(), 12_345L, "Вода после чтения");
            force(test, pos, false);
        }).thenSucceed();
    }

    private static void force(GameTestHelper test, BlockPos pos, boolean force) {
        for (int x = pos.getX() >> 4; x <= ((pos.getX() + 10) >> 4); x++) {
            for (int z = pos.getZ() >> 4; z <= ((pos.getZ() + 4) >> 4); z++) {
                test.getLevel().setChunkForced(x, z, force);
            }
        }
    }
}
