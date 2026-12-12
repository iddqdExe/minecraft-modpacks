package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.api.transfer.item.SimpleInventoryStorage;
import rearth.oritech.port.bridge.ItemBridge;
import rearth.oritech.port.neo.transfer.item.ItemResource;

class ItemBridgeTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void fabricViewInsertSplitsByStackLimit() {
        var inventory = new SimpleInventoryStorage(2, () -> {});
        var view = ItemBridge.toFabric(inventory);
        assertEquals(2, view.getSlotCount());
        try (var tx = Transaction.openOuter()) {
            assertEquals(100, view.insert(ItemVariant.of(Items.STONE), 100, tx));
            tx.commit();
        }
        assertEquals(64, inventory.getItem(0).getCount());
        assertEquals(36, inventory.getItem(1).getCount());
        assertEquals(ItemVariant.of(Items.STONE), view.getSlot(0).getResource());
        assertEquals(64, view.getSlot(0).getAmount());
        assertEquals(64, view.getSlot(0).getCapacity());
    }

    @Test
    void fabricViewExtractAndAbort() {
        var inventory = new SimpleInventoryStorage(1, () -> {});
        inventory.set(0, ItemResource.of(Items.DIRT), 10);
        var view = ItemBridge.toFabric(inventory);
        try (var tx = Transaction.openOuter()) {
            assertEquals(10, view.extract(ItemVariant.of(Items.DIRT), 64, tx));
        }
        assertEquals(10, inventory.getItem(0).getCount());
        try (var tx = Transaction.openOuter()) {
            assertEquals(4, view.extract(ItemVariant.of(Items.DIRT), 4, tx));
            tx.commit();
        }
        assertEquals(6, inventory.getItem(0).getCount());
    }

    @Test
    void onUpdateRunsOnlyAfterCommit() {
        var updates = new int[1];
        var inventory = new SimpleInventoryStorage(1, () -> updates[0]++);
        var view = ItemBridge.toFabric(inventory);
        try (var tx = Transaction.openOuter()) {
            view.insert(ItemVariant.of(Items.STONE), 5, tx);
            assertEquals(0, updates[0]);
        }
        assertEquals(0, updates[0]);
        try (var tx = Transaction.openOuter()) {
            view.insert(ItemVariant.of(Items.STONE), 5, tx);
            tx.commit();
        }
        assertEquals(1, updates[0]);
    }

    @Test
    void componentsSurviveTheBridge() {
        var inventory = new SimpleInventoryStorage(1, () -> {});
        var view = ItemBridge.toFabric(inventory);
        var named = ItemVariant.of(Items.STONE, DataComponentPatch.builder().set(DataComponents.CUSTOM_NAME, Component.literal("x")).build());
        try (var tx = Transaction.openOuter()) {
            assertEquals(3, view.insert(named, 3, tx));
            assertEquals(0, view.extract(ItemVariant.of(Items.STONE), 3, tx), "без компонента — другой ресурс");
            tx.commit();
        }
        assertEquals(Component.literal("x"), inventory.getItem(0).get(DataComponents.CUSTOM_NAME));
        assertEquals(named, view.getSlot(0).getResource());
    }

    @Test
    void foreignContainerSeenAsResourceHandler() {
        var container = new SimpleContainer(3);
        var handler = ItemBridge.fromFabric(ContainerStorage.of(container, null));
        assertEquals(3, handler.size());
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(70, handler.insert(ItemResource.of(Items.DIRT), 70, tx));
            tx.commit();
        }
        assertEquals(64, container.getItem(0).getCount());
        assertEquals(6, container.getItem(1).getCount());
        assertEquals(ItemResource.of(Items.DIRT), handler.getResource(1));
        assertEquals(6, handler.getAmountAsLong(1));
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(6, handler.extract(1, ItemResource.of(Items.DIRT), 10, tx));
            tx.commit();
        }
        assertTrue(container.getItem(1).isEmpty());
    }

    @Test
    void roundTripReturnsOriginalObjects() {
        var inventory = new SimpleInventoryStorage(1, () -> {});
        assertSame(inventory, ItemBridge.fromFabric(ItemBridge.toFabric(inventory)));
        var foreign = ContainerStorage.of(new SimpleContainer(1), null);
        assertSame(foreign, ItemBridge.toFabric(ItemBridge.fromFabric(foreign)));
    }
}
