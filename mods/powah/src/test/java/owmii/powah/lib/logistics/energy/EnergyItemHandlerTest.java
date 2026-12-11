package owmii.powah.lib.logistics.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import owmii.powah.components.PowahComponents;
import owmii.powah.lib.item.IEnergyContainingItem;
import owmii.powah.test.TestBootstrap;

/**
 * Энергия в предмете через ContainerItemContext: запас в компоненте, ёмкость и скорость — от предмета.
 */
class EnergyItemHandlerTest {
    static {
        TestBootstrap.init();
    }

    private static final IEnergyContainingItem.Info INFO = new IEnergyContainingItem.Info(1000, 100, 50);

    private static final class Slot extends SingleStackStorage {
        ItemStack stack;

        Slot(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        protected ItemStack getStack() {
            return stack;
        }

        @Override
        protected void setStack(ItemStack stack) {
            this.stack = stack;
        }
    }

    private static long stored(ItemStack stack) {
        return stack.getOrDefault(PowahComponents.ENERGY_STORED, 0L);
    }

    private static ItemStack charged(int count, long energy) {
        var stack = new ItemStack(Items.STONE, count);
        stack.set(PowahComponents.ENERGY_STORED, energy);
        return stack;
    }

    @Test
    void insertIsLimitedByMaxInsertPerItem() {
        var slot = new Slot(new ItemStack(Items.STONE));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);

        long inserted;
        try (var tx = Transaction.openOuter()) {
            inserted = handler.insert(500, tx);
            tx.commit();
        }

        assertEquals(100, inserted);
        assertEquals(100, stored(slot.stack));
    }

    @Test
    void insertSplitsEvenlyAcrossStack() {
        var slot = new Slot(new ItemStack(Items.STONE, 4));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);

        long inserted;
        try (var tx = Transaction.openOuter()) {
            inserted = handler.insert(203, tx);
            tx.commit();
        }

        assertEquals(200, inserted);
        assertEquals(4, slot.stack.getCount());
        assertEquals(50, stored(slot.stack));
        assertEquals(200, handler.getAmount());
        assertEquals(4000, handler.getCapacity());
    }

    @Test
    void extractIsLimitedByMaxExtractAndStored() {
        var slot = new Slot(charged(1, 30));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);

        long extracted;
        try (var tx = Transaction.openOuter()) {
            extracted = handler.extract(500, tx);
            tx.commit();
        }

        assertEquals(30, extracted);
        assertEquals(0, stored(slot.stack));
    }

    @Test
    void insertStopsAtCapacity() {
        var slot = new Slot(charged(1, 950));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);

        long inserted;
        try (var tx = Transaction.openOuter()) {
            inserted = handler.insert(100, tx);
            tx.commit();
        }

        assertEquals(50, inserted);
        assertEquals(1000, stored(slot.stack));
    }

    @Test
    void abortedTransactionLeavesItemUnchanged() {
        var slot = new Slot(charged(1, 500));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);

        try (var tx = Transaction.openOuter()) {
            handler.extract(50, tx);
            tx.abort();
        }

        assertEquals(500, stored(slot.stack));
    }

    @Test
    void otherItemInSlotGivesNothing() {
        var slot = new Slot(charged(1, 500));
        var handler = new EnergyItemHandler(ContainerItemContext.ofSingleSlot(slot), INFO);
        var dirt = new ItemStack(Items.DIRT);
        dirt.set(PowahComponents.ENERGY_STORED, 500L);
        slot.stack = dirt;

        long extracted;
        long inserted;
        try (var tx = Transaction.openOuter()) {
            extracted = handler.extract(50, tx);
            inserted = handler.insert(50, tx);
            tx.commit();
        }

        assertEquals(0, extracted);
        assertEquals(0, inserted);
        assertEquals(0, handler.getAmount());
        assertEquals(0, handler.getCapacity());
    }
}
