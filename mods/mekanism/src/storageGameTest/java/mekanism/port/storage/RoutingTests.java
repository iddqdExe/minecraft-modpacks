package mekanism.port.storage;

import java.util.UUID;
import mekanism.api.RelativeSide;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.qio.filter.QIOItemStackFilter;
import mekanism.common.content.transporter.SorterItemStackFilter;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityLogisticalSorter;
import mekanism.common.tile.TileEntityQuantumEntangloporter;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.qio.TileEntityQIOExporter;
import mekanism.common.tile.qio.TileEntityQIOImporter;
import mekanism.common.tile.qio.TileEntityQIORedstoneAdapter;
import mekanism.port.bridge.ItemBridge;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static mekanism.common.lib.frequency.FrequencyTypes.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.port.storage.DriveTests.*;
import static mekanism.port.storage.DriveTests.Samples.*;
import static mekanism.port.storage.StorageRoom.ROOM;

public class RoutingTests {
    private static BarrelBlockEntity barrel(GameTestHelper test, BlockPos pos) {
        test.setBlock(pos, Blocks.BARREL);
        return test.getBlockEntity(pos, BarrelBlockEntity.class);
    }

    private static int count(BarrelBlockEntity barrel, ItemResource type) {
        int total = 0;
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            var stack = barrel.getItem(i);
            if (type.matches(stack)) total += stack.count();
        }
        return total;
    }

    @GameTest(structure = ROOM, maxTicks = 240)
    public void sorterResumes(GameTestHelper test) {
        var pos = new BlockPos(4, 2, 5);
        var source = barrel(test, pos.south());
        var target = barrel(test, pos.north(3));
        source.setItem(0, B.toStack(7));
        source.setItem(1, A.toStack(21));
        test.setBlock(pos, LOGISTICAL_SORTER.defaultState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        var sorter = test.getBlockEntity(pos, TileEntityLogisticalSorter.class);
        var filter = new SorterItemStackFilter();
        filter.setItemType(A);
        test.assertTrue(sorter.getFilterManager().addFilter(filter), "Фильтр по компонентам");
        test.setBlock(pos.north(), BASIC_LOGISTICAL_TRANSPORTER.value());
        test.startSequence().thenExecuteAfter(25, () -> {
            test.assertValueEqual(count(source, A), 21, "Неполный маршрут не должен забирать стопку");
            test.setBlock(pos.north(2), BASIC_LOGISTICAL_TRANSPORTER.value());
        }).thenWaitUntil(() -> test.assertValueEqual(count(target, A), 21, "Доставка после подключения"))
          .thenExecuteAfter(25, () -> {
              test.assertValueEqual(source.countItem(Items.IRON_INGOT), 7, "Остаток источника");
              test.assertValueEqual(count(source, B), 7, "Фильтр перепутал компоненты");
              test.assertValueEqual(target.countItem(Items.IRON_INGOT), 21, "Лишние слитки на выходе");
          }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 240)
    public void importDetectExport(GameTestHelper test) {
        var owner = UUID.randomUUID();
        var array = array(test, owner, 1);
        var frequency = array.getQIOFrequency();
        var input = new BlockPos(3, 2, 4);
        var output = input.east(3);
        test.setBlock(input, QIO_IMPORTER.value());
        test.setBlock(output, QIO_EXPORTER.value());
        test.setBlock(input.above(2), QIO_REDSTONE_ADAPTER.value());
        var importer = test.getBlockEntity(input, TileEntityQIOImporter.class);
        var exporter = test.getBlockEntity(output, TileEntityQIOExporter.class);
        var sensor = test.getBlockEntity(input.above(2), TileEntityQIORedstoneAdapter.class);
        var source = barrel(test, input.relative(importer.getDirection().getOpposite()));
        var target = barrel(test, output.relative(exporter.getDirection().getOpposite()));
        source.setItem(0, B.toStack(9));
        source.setItem(1, A.toStack(60));
        source.setItem(2, A.toStack(20));
        for (var tile : java.util.List.of(importer, exporter)) {
            var filter = new QIOItemStackFilter();
            filter.setItemType(A);
            test.assertTrue(tile.getFilterManager().addFilter(filter), "Фильтр QIO");
        }
        importer.setFrequency(QIO, frequency.getIdentity(), owner);
        sensor.setFrequency(QIO, frequency.getIdentity(), owner);
        sensor.handleStackChange(A.toStack());
        sensor.handleCountChange(80);
        test.startSequence()
            .thenWaitUntil(() -> test.assertValueEqual(frequency.getStored(A), 64L, "Первый пакет импорта"))
            .thenWaitUntil(() -> test.assertValueEqual(sensor.getRedstoneLevel(null), 15, "Порог в 80 слитков"))
            .thenExecute(() -> {
                test.assertValueEqual(frequency.getStored(A), 80L, "Импорт");
                test.assertValueEqual(count(source, B), 9, "Отфильтрованный остаток");
                array.getFrequencyComponent().unsetFrequency(QIO);
                exporter.setFrequency(QIO, frequency.getIdentity(), owner);
            }).thenExecuteAfter(20, () -> {
                test.assertValueEqual(sensor.getRedstoneLevel(null), 0, "Сигнал без диска");
                test.assertValueEqual(frequency.getTotalItemCount(), 0L, "Доступно без массива");
                test.assertTrue(target.isEmpty(), "Выдано без массива");
                array.setFrequency(QIO, frequency.getIdentity(), owner);
                store(test, frequency, B, 3);
            }).thenWaitUntil(() -> test.assertValueEqual(count(target, A), 80, "Доставка после подключения"))
            .thenExecuteAfter(15, () -> {
                test.assertValueEqual(frequency.getTotalItemCount(), 3L, "Остаток на диске");
                test.assertValueEqual(frequency.getStored(B), 3L, "Экспортёр перепутал компоненты");
                test.assertValueEqual(source.countItem(Items.IRON_INGOT), 9, "Остаток источника");
                test.assertValueEqual(target.countItem(Items.IRON_INGOT), 80, "Остаток получателя");
                test.assertValueEqual(sensor.getRedstoneLevel(null), 0, "Сигнал после экспорта");
            }).thenSucceed();
    }

    static TileEntityQuantumEntangloporter quantum(GameTestHelper test, BlockPos pos, UUID owner) {
        test.setBlock(pos, QUANTUM_ENTANGLOPORTER.value());
        var tile = test.getBlockEntity(pos, TileEntityQuantumEntangloporter.class);
        tile.applyComponentsFromItemStack(new ItemStack(QUANTUM_ENTANGLOPORTER.value()));
        tile.getSecurity().setOwnerUUID(owner);
        var side = RelativeSide.fromDirections(tile.getDirection(), Direction.UP);
        var config = tile.getConfig().getConfig(TransmissionType.ITEM);
        config.setDataType(DataType.INPUT_OUTPUT, side);
        tile.getConfig().sideChanged(TransmissionType.ITEM, side);
        return tile;
    }

    @GameTest(structure = ROOM, maxTicks = 160)
    public void trustedQuantumLink(GameTestHelper test) {
        var owner = UUID.randomUUID();
        var guest = UUID.randomUUID();
        var left = quantum(test, POS, owner);
        var right = quantum(test, POS.east(5), guest);
        var id = new FrequencyIdentity("Обмен", SecurityMode.TRUSTED, owner);
        left.setFrequency(INVENTORY, id, owner);
        right.setFrequency(INVENTORY, id, guest);
        test.assertTrue(left.getFreq() != right.getFreq(), "Доступ до выдачи доверия");
        var security = left.getSecurity().getFrequency();
        security.addTrusted(guest, "guest");
        right.setFrequency(INVENTORY, id, guest);
        test.assertTrue(left.getFreq() == right.getFreq(), "Доверенный получатель");
        var source = ItemStorage.SIDED.find(test.getLevel(), left.getBlockPos(), Direction.UP);
        var target = ItemStorage.SIDED.find(test.getLevel(), right.getBlockPos(), Direction.UP);
        var variant = ItemBridge.toVariant(A);
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(source.insert(variant, 34, tx), 34L, "Ввод в частоту");
            tx.commit();
        }
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(target.extract(ItemBridge.toVariant(B), 1, tx), 0L, "Изъятие другого типа");
            test.assertValueEqual(target.extract(variant, 13, tx), 13L, "Изъятие доверенным получателем");
            tx.commit();
        }
        security.removeTrusted(0);
        test.startSequence().thenWaitUntil(() -> test.assertTrue(right.getFreq() == null, "Отзыв доверия"))
            .thenExecute(() -> {
                try (var tx = Transaction.openOuter()) {
                    test.assertValueEqual(target.extract(variant, 21, tx), 0L, "Доступ через старый порт");
                    test.assertValueEqual(source.extract(variant, 64, tx), 21L, "Баланс владельца");
                    tx.commit();
                }
            }).thenSucceed();
    }
}
