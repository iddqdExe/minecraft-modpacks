package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.minecraft.world.SimpleContainer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.port.neo.capabilities.Capabilities;
import rearth.oritech.port.neo.transfer.access.ItemAccess;
import rearth.oritech.port.neo.transfer.energy.ItemAccessEnergyHandler;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.Transaction;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

class ItemAccessTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void forStackCommitUpdatesOriginalStackInPlace() {
        var stack = new ItemStack(Items.DIAMOND_SWORD);
        var access = ItemAccess.forStack(stack);
        try (var tx = Transaction.openRoot()) {
            assertEquals(1, access.exchange(ItemResource.of(stack).with(DataComponents.DAMAGE, 5), 1, tx));
            tx.commit();
        }
        assertEquals(1, stack.getCount());
        assertEquals(5, stack.getDamageValue());
        assertEquals(5, access.getResource().toStack().getDamageValue());
    }

    @Test
    void forStackAbortLeavesStackUntouched() {
        var stack = new ItemStack(Items.DIAMOND_SWORD);
        var access = ItemAccess.forStack(stack);
        try (var tx = Transaction.openRoot()) {
            access.exchange(ItemResource.of(stack).with(DataComponents.DAMAGE, 5), 1, tx);
        }
        assertEquals(0, stack.getDamageValue());
        assertEquals(1, stack.getCount());
    }

    @Test
    void forStackRefusesOtherItems() {
        var access = ItemAccess.forStack(new ItemStack(Items.STICK));
        try (var tx = Transaction.openRoot()) {
            assertEquals(0, access.insert(ItemResource.of(Items.STONE), 1, tx));
        }
    }

    @Test
    void energyItemHandlerChargesStackThroughComponent() {
        var stack = new ItemStack(Items.STICK);
        var handler = new ItemAccessEnergyHandler(ItemAccess.forStack(stack), DataComponents.DAMAGE, 1000, 100, 100);
        try (var tx = Transaction.openRoot()) {
            assertEquals(100, handler.insert(500, tx));
            tx.commit();
        }
        assertEquals(100, stack.get(DataComponents.DAMAGE));
        assertEquals(100, handler.getAmountAsLong());
        assertEquals(1000, handler.getCapacityAsLong());
    }

    @Test
    void oritechEnergyItemIsVisibleToOtherModsThroughTeamRebornLookup() {
        Capabilities.Energy.ITEM.registerForItems((stack, access) -> new ItemAccessEnergyHandler(access, DataComponents.DAMAGE, 1000, 100, 100), Items.BONE);
        var container = new SimpleContainer(new ItemStack(Items.BONE));
        var context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0));
        EnergyStorage foreignView = context.find(EnergyStorage.ITEM);
        assertNotNull(foreignView);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            assertEquals(100, foreignView.insert(250, tx));
            tx.commit();
        }
        assertEquals(100, container.getItem(0).get(DataComponents.DAMAGE));

        var stack = new ItemStack(Items.BONE);
        var own = Capabilities.Energy.ITEM.getCapability(stack, ItemAccess.forStack(stack));
        assertNotNull(own);
        try (var tx = Transaction.openRoot()) {
            assertEquals(100, own.insert(100, tx));
            tx.commit();
        }
        assertEquals(100, stack.get(DataComponents.DAMAGE));
    }

    @Test
    void foreignEnergyItemIsVisibleThroughCapability() {
        var foreignStorage = new SimpleEnergyStorage(5000, 10, 10);
        EnergyStorage.ITEM.registerForItems((stack, context) -> foreignStorage, Items.BLAZE_ROD);
        var stack = new ItemStack(Items.BLAZE_ROD);
        var handler = Capabilities.Energy.ITEM.getCapability(stack, ItemAccess.forStack(stack));
        assertNotNull(handler);
        assertEquals(5000, handler.getCapacityAsLong());
        assertNull(Capabilities.Energy.ITEM.getCapability(new ItemStack(Items.FEATHER), ItemAccess.forStack(new ItemStack(Items.FEATHER))));
    }

    @Test
    void handlerIndexStrictAccessSeesOnlyItsSlot() {
        var inventory = new rearth.oritech.api.transfer.item.SimpleInventoryStorage(2, () -> {});
        inventory.set(1, ItemResource.of(Items.APPLE), 3);
        var access = ItemAccess.forHandlerIndexStrict(inventory, 1);
        assertEquals(ItemResource.of(Items.APPLE), access.getResource());
        assertEquals(3, access.getAmount());
        try (var tx = Transaction.openRoot()) {
            assertEquals(0, access.insert(ItemResource.of(Items.STONE), 1, tx), "чужой предмет не уходит в соседний слот");
            assertEquals(2, access.extract(ItemResource.of(Items.APPLE), 2, tx));
            tx.commit();
        }
        assertSame(Items.APPLE, inventory.getItem(1).getItem());
        assertEquals(1, inventory.getItem(1).getCount());
    }
}
