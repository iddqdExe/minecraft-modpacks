package mekanism.port.storage;

import mekanism.api.security.SecurityMode;
import mekanism.common.content.qio.QIOGlobalItemLookup;
import mekanism.common.inventory.container.item.PortableQIODashboardContainer;
import mekanism.common.inventory.container.item.QIOFrequencySelectItemContainer;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.network.to_server.frequency.PacketSetFrequencyColor;
import mekanism.common.network.to_server.frequency.PacketSetItemFrequency;
import mekanism.common.network.to_server.qio.PacketQIOItemViewerSlotTake;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismItems;
import mekanism.common.util.ItemAccessUtils;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import static mekanism.common.lib.frequency.FrequencyTypes.QIO;
import static mekanism.port.storage.DriveTests.*;
import static mekanism.port.storage.DriveTests.Samples.*;

public class FrequencyTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static void handheld(ServerPlayer player) {
        var stack = new ItemStack(MekanismItems.PORTABLE_QIO_DASHBOARD.value());
        stack.set(MekanismDataComponents.OWNER.get(), player.getUUID());
        player.setItemInHand(HAND, stack);
        player.containerMenu = new QIOFrequencySelectItemContainer(1, player.getInventory(), HAND,
                ItemAccessUtils.playerHandAccess(player, HAND));
    }

    private static void finish(GameTestHelper test, ServerPlayer... players) {
        for (var player : players) {
            player.closeContainer();
            test.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    @GameTest
    public void privateAndPublic(GameTestHelper test) {
        var owner = test.makeMockServerPlayerInLevel();
        var visitor = test.makeMockServerPlayerInLevel();
        try {
            var array = array(test, owner.getUUID(), 1);
            var personal = array.getQIOFrequency();
            store(test, personal, A, 33);
            handheld(visitor);
            var guest = context(test, visitor);
            new PacketSetItemFrequency(true, QIO, personal.getIdentity(), HAND).handle(guest);
            var selected = visitor.getItemInHand(HAND).get(MekanismDataComponents.QIO_FREQUENCY.get()).frequency().orElseThrow();
            test.assertTrue(selected.ownerMatches(visitor.getUUID()) && selected != personal && selected.getStored(A) == 0,
                    "Совпадение имени открыло частную сеть");
            new PacketSetItemFrequency(false, QIO, personal.getIdentity(), HAND).handle(guest);
            test.assertTrue(!personal.isRemoved() && personal.getStored(A) == 33, "Удаление чужой частной сети");
            var id = new FrequencyIdentity("Зал" + owner.getUUID().toString().substring(0, 8), SecurityMode.PUBLIC, owner.getUUID());
            array.setFrequency(QIO, id, owner.getUUID());
            var shared = array.getQIOFrequency();
            new PacketSetItemFrequency(true, QIO, id, HAND).handle(guest);
            var bound = visitor.getItemInHand(HAND).get(MekanismDataComponents.QIO_FREQUENCY.get());
            test.assertTrue(bound.frequency().orElseThrow() == shared && shared.getStored(A) == 33, "Общая сеть");
            var color = shared.getColor();
            var change = new PacketSetFrequencyColor(shared, true);
            change.handle(guest);
            new PacketSetItemFrequency(false, QIO, id, HAND).handle(guest);
            test.assertTrue(shared.getColor() == color && !shared.isRemoved(), "Посетитель изменил общую сеть");
            handheld(owner);
            change.handle(context(test, owner));
            test.assertValueEqual(shared.getColor(), color.getNext(), "Смена цвета владельцем");
            new PacketSetItemFrequency(false, QIO, id, HAND).handle(context(test, owner));
            test.assertTrue(shared.isRemoved(), "Удаление владельцем");
            array.setFrequency(QIO, personal.getIdentity(), owner.getUUID());
            test.assertValueEqual(personal.getStored(A), 33L, "Возврат диска на частную сеть");
        } finally {
            finish(test, owner, visitor);
        }
        test.succeed();
    }

    @GameTest
    public void trustedHandheldRevocation(GameTestHelper test) {
        var owner = test.makeMockServerPlayerInLevel();
        var guest = test.makeMockServerPlayerInLevel();
        try {
            var array = array(test, owner.getUUID(), 1);
            var id = new FrequencyIdentity("Доверие", SecurityMode.TRUSTED, owner.getUUID());
            array.setFrequency(QIO, id, owner.getUUID());
            var frequency = array.getQIOFrequency();
            store(test, frequency, A, 12);
            var security = array.getSecurity().getFrequency();
            security.addTrusted(guest.getUUID(), "guest");
            handheld(guest);
            var context = context(test, guest);
            new PacketSetItemFrequency(true, QIO, id, HAND).handle(context);
            guest.closeContainer();
            MekanismItems.PORTABLE_QIO_DASHBOARD.value().use(test.getLevel(), guest, HAND);
            test.assertTrue(guest.containerMenu instanceof PortableQIODashboardContainer, "Открытие переносной панели");
            var take = new PacketQIOItemViewerSlotTake(QIOGlobalItemLookup.instance().getUUIDForType(A), 4);
            take.handle(context);
            test.assertValueEqual(frequency.getStored(A), 8L, "Доверенный игрок не получил доступ");
            security.removeTrusted(0);
            take.handle(context);
            test.assertValueEqual(frequency.getStored(A), 8L, "Выдано после отзыва доверия");
            test.assertTrue(ItemStack.matches(guest.containerMenu.getCarried(), A.toStack(4)), "Остаток игрока");
        } finally {
            finish(test, owner, guest);
        }
        test.succeed();
    }
}
