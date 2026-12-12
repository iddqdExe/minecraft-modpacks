package mekanism.port.storage;

import java.util.UUID;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.content.qio.QIOGlobalItemLookup;
import mekanism.common.inventory.container.tile.QIODashboardContainer;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.network.to_client.qio.BulkQIOData;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotPlace;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotShiftTake;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotTake;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static mekanism.port.storage.DriveTests.Samples.*;

public class DriveTests {
    static final BlockPos POS = new BlockPos(1, 1, 1);
    // Fabric загружает класс тестов до привязки компонентов предметов.
    static final class Samples {
        static final ItemResource A = named("А");
        static final ItemResource B = named("Б");
    }

    private static ItemResource named(String name) {
        return ItemResource.of(Items.IRON_INGOT).with(DataComponents.CUSTOM_NAME, Component.literal(name));
    }

    static TileEntityQIODriveArray array(GameTestHelper test, UUID owner, int count) {
        test.setBlock(POS, MekanismBlocks.QIO_DRIVE_ARRAY.value());
        var array = test.getBlockEntity(POS, TileEntityQIODriveArray.class);
        array.getSecurity().setOwnerUUID(owner);
        array.setFrequency(FrequencyTypes.QIO, new FrequencyIdentity("Диски", SecurityMode.PRIVATE, owner), owner);
        for (int i = 0; i < count; i++) {
            array.getDriveSlots().get(i).setContents(ItemResource.of(MekanismItems.BASE_QIO_DRIVE.value()), 1, null);
        }
        test.assertValueEqual(array.getQIOFrequency().getTotalItemCountCapacity(), count * 16_000L, "Ёмкость дисков");
        return array;
    }

    static void store(GameTestHelper test, QIOFrequency frequency, ItemResource type, long amount) {
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(frequency.massInsert(type, amount, tx), amount, "Запись в сеть");
            tx.commit();
        }
    }

    @GameTest
    public void sameSizeExchangeOnDisk(GameTestHelper test) {
        var array = array(test, UUID.randomUUID(), 1);
        var frequency = array.getQIOFrequency();
        var slot = array.getDriveSlots().getFirst();
        store(test, frequency, A, 19);
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(frequency.massExtract(A, 19, tx), 19L, "Изъятие А");
            test.assertValueEqual(frequency.massInsert(B, 19, tx), 19L, "Запись Б");
            tx.commit();
        }
        test.assertValueEqual(frequency.getStored(B), 19L, "После обмена");
        var disk = slot.resource();
        slot.setContents(ItemResource.EMPTY, 0, null);
        test.assertValueEqual(frequency.getTotalItemCount(), 0L, "Остаток без диска");
        slot.setContents(disk, 1, null);
        test.assertValueEqual(frequency.getStored(B), 19L, "На снятом диске пропал Б");
        test.assertValueEqual(frequency.getStored(A), 0L, "На снятом диске вернулся А");
        test.succeed();
    }

    @GameTest
    public void splitCommitAndRollback(GameTestHelper test) {
        var array = array(test, UUID.randomUUID(), 2);
        var frequency = array.getQIOFrequency();
        store(test, frequency, A, 16_007);
        test.assertValueEqual(frequency.getDriveKeys(A).size(), 2, "Оба диска заняты");
        try (var outer = Transaction.openRoot()) {
            try (var child = Transaction.open(outer)) {
                test.assertValueEqual(frequency.massExtract(A, 16_006, child), 16_006L, "Изъятие с двух дисков");
                test.assertValueEqual(frequency.massInsert(B, 32_000, child), 31_999L, "Ограничение объёма");
                child.commit();
            }
            test.assertValueEqual(frequency.getStored(A), 1L, "Промежуточный остаток");
        }
        var first = array.getDriveSlots().getFirst();
        var second = array.getDriveSlots().get(1);
        var d1 = first.resource();
        var d2 = second.resource();
        first.setContents(ItemResource.EMPTY, 0, null);
        second.setContents(ItemResource.EMPTY, 0, null);
        test.assertValueEqual(frequency.getTotalItemCountCapacity(), 0L, "Нет дисков");
        first.setContents(d2, 1, null);
        second.setContents(d1, 1, null);
        test.assertValueEqual(frequency.getStored(A), 16_007L, "Откат после перестановки");
        test.assertValueEqual(frequency.getStored(B), 0L, "Лишний предмет после отката");
        test.assertValueEqual(frequency.getTotalItemTypes(false), 1, "Число типов");
        test.succeed();
    }

    static IPayloadContext context(GameTestHelper test, ServerPlayer player) {
        return new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Лишний ответ"); }
            @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
        };
    }

    @GameTest
    public void staleDashboardTransfers(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        try {
            var frequency = array(test, player.getUUID(), 1).getQIOFrequency();
            var pos = POS.east();
            test.setBlock(pos, MekanismBlocks.QIO_DASHBOARD.value());
            var tile = test.getBlockEntity(pos, TileEntityQIODashboard.class);
            player.setPos(Vec3.atCenterOf(tile.getBlockPos().north()));
            tile.getSecurity().setOwnerUUID(player.getUUID());
            tile.setFrequency(FrequencyTypes.QIO, frequency.getIdentity(), player.getUUID());
            var menu = new QIODashboardContainer(1, player.getInventory(), tile, false, BulkQIOData.INITIAL_SERVER);
            player.containerMenu = menu;
            var context = context(test, player);
            menu.setCarried(A.toStack(13));
            var place = new PacketQIOItemViewerSlotPlace(11);
            place.handle(context);
            test.assertValueEqual(frequency.getStored(A), 11L, "Внесено через панель");
            var uuid = QIOGlobalItemLookup.instance().getUUIDForType(A);
            var take = new PacketQIOItemViewerSlotTake(uuid, 3);
            take.handle(context);
            test.assertTrue(A.matches(menu.getCarried()) && menu.getCarried().count() == 5, "На курсоре 5");
            player.setPos(Vec3.atCenterOf(tile.getBlockPos().north(40)));
            test.assertFalse(menu.stillValid(player), "Панель не должна быть доступна");
            take.handle(context);
            test.assertValueEqual(frequency.getStored(A), 8L, "Удалённое изъятие");
            place.handle(context);
            test.assertValueEqual(frequency.getStored(A), 8L, "Удалённая вставка");
            var shift = new PacketQIOItemViewerSlotShiftTake(uuid);
            shift.handle(context);
            test.assertValueEqual(frequency.getStored(A), 8L, "Удалённый быстрый перенос");
            player.setPos(Vec3.atCenterOf(tile.getBlockPos().north()));
            shift.handle(context);
            test.assertValueEqual(frequency.getStored(A), 0L, "Быстрый перенос рядом");
            test.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 8, "В инвентаре 8");
            test.assertValueEqual(menu.getCarried().count(), 5, "На курсоре 5 после переноса");
        } finally {
            player.closeContainer();
            test.getLevel().getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }
}
