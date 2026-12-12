package mekanism.port.storage;

import java.util.UUID;
import mekanism.api.security.SecurityMode;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import static mekanism.port.storage.DriveTests.*;
import static mekanism.port.storage.DriveTests.Samples.*;

public class ChunkTests {
    @GameTest(maxTicks = 800)
    public void arrayUnload(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(POS).east(1_024);
        var chunk = ChunkPos.containing(pos);
        class Events {
            boolean unloaded, reloaded;

            void force(boolean forced) {
                world.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, forced);
            }
        }
        var events = new Events();
        ServerChunkEvents.CHUNK_UNLOAD.register((level, data) -> {
            if (world == level && chunk.equals(data.getPos())) events.unloaded = true;
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, data, fresh) -> {
            if (events.unloaded && world == level && chunk.equals(data.getPos())) events.reloaded = true;
        });
        events.force(true);
        var owner = UUID.randomUUID();
        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(pos, MekanismBlocks.QIO_DRIVE_ARRAY.defaultState());
        var array = (TileEntityQIODriveArray) world.getBlockEntity(pos);
        array.getSecurity().setOwnerUUID(owner);
        array.setFrequency(FrequencyTypes.QIO, new FrequencyIdentity("Выгрузка", SecurityMode.PRIVATE, owner), owner);
        array.getDriveSlots().getFirst().setContents(ItemResource.of(MekanismItems.BASE_QIO_DRIVE.value()), 1, null);
        var frequency = array.getQIOFrequency();
        store(test, frequency, A, 7_000);
        store(test, frequency, B, 8_000);
        test.startSequence().thenExecuteAfter(12, () -> events.force(false))
            .thenWaitUntil(() -> test.assertTrue(events.unloaded && array.isRemoved(), "Не выгрузился чанк с массивом"))
            .thenExecute(() -> {
                test.assertValueEqual(frequency.getTotalItemCountCapacity(), 0L, "Диск остался доступен");
                try (var tx = Transaction.openRoot()) {
                    test.assertValueEqual(frequency.massExtract(A, 64, tx), 0L, "Изъятие из выгруженного чанка");
                    test.assertValueEqual(frequency.massInsert(B, 64, tx), 0L, "Вставка в выгруженный чанк");
                    tx.commit();
                }
                events.force(true);
            })
            .thenWaitUntil(() -> test.assertTrue(events.reloaded, "Нет загрузки чанка"))
            .thenWaitUntil(() -> test.assertValueEqual(frequency.getTotalItemCountCapacity(), 16_000L, "Подключение диска"))
            .thenExecuteAfter(8, () -> {
                var restored = (TileEntityQIODriveArray) world.getBlockEntity(pos);
                test.assertTrue(restored != array && restored.getQIOFrequency() == frequency, "Переподключение к исходной частоте");
                test.assertValueEqual(frequency.getStored(A), 7_000L, "Первый тип после загрузки");
                test.assertValueEqual(frequency.getStored(B), 8_000L, "Второй тип после загрузки");
                test.assertValueEqual(frequency.getTotalItemCount(), 15_000L, "Повторная регистрация диска");
                world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                events.force(false);
                System.out.println("QIO " + chunk + " unload/load, 7000 + 8000");
            }).thenSucceed();
    }
}
