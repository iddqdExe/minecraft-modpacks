package owmii.powah.lib.logistics.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import owmii.powah.test.TestBootstrap;

/**
 * Инвентарь Powah — слоты в NonNullList, наружу — SlottedStorage Fabric.
 */
class ItemStackHandlerTest {
    static {
        TestBootstrap.init();
    }

    private static final ItemVariant STONE = ItemVariant.of(Items.STONE);
    private static final ItemVariant DIRT = ItemVariant.of(Items.DIRT);

    private static long insert(ItemStackHandler handler, ItemVariant item, long amount) {
        try (var tx = Transaction.openOuter()) {
            long inserted = handler.insert(item, amount, tx);
            tx.commit();
            return inserted;
        }
    }

    @Test
    void insertStacksBeforeUsingEmptySlot() {
        var handler = new ItemStackHandler(3);
        handler.setStackInSlot(1, new ItemStack(Items.STONE, 10));

        long inserted = insert(handler, STONE, 5);

        assertEquals(5, inserted);
        assertEquals(15, handler.getStackInSlot(1).getCount());
        assertTrue(handler.getStackInSlot(0).isEmpty());
    }

    @Test
    void slotLimitCapsInsert() {
        var handler = new ItemStackHandler(2) {
            @Override
            protected int getSlotLimit(int slot) {
                return 16;
            }
        };

        long inserted = insert(handler, STONE, 40);

        assertEquals(32, inserted);
    }

    @Test
    void invalidItemIsRejected() {
        var handler = new ItemStackHandler(2) {
            @Override
            public boolean isValid(int slot, ItemVariant resource) {
                return !resource.isOf(Items.DIRT);
            }
        };

        assertEquals(0, insert(handler, DIRT, 5));
        assertEquals(5, insert(handler, STONE, 5));
    }

    @Test
    void abortedTransactionRevertsSlots() {
        var handler = new ItemStackHandler(2);
        insert(handler, STONE, 10);

        try (var tx = Transaction.openOuter()) {
            handler.extract(STONE, 10, tx);
            handler.insert(DIRT, 3, tx);
            tx.abort();
        }

        assertEquals(10, handler.getStackInSlot(0).getCount());
        assertTrue(handler.getStackInSlot(1).isEmpty());
    }

    @Test
    void contentsChangedFiresOnCommitForChangedSlot() {
        var changed = new int[2];
        var handler = new ItemStackHandler(2) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousContents) {
                changed[index]++;
            }
        };

        insert(handler, STONE, 3);

        assertEquals(1, changed[0]);
        assertEquals(0, changed[1]);
    }

    @Test
    void extractByIndexRespectsCanExtract() {
        var handler = new ItemStackHandler(2) {
            @Override
            public boolean canExtract(int slot, ItemVariant resource) {
                return slot != 0;
            }
        };
        handler.setStackInSlot(0, new ItemStack(Items.STONE, 4));
        handler.setStackInSlot(1, new ItemStack(Items.STONE, 4));

        long fromLocked;
        long fromFree;
        try (var tx = Transaction.openOuter()) {
            fromLocked = handler.extract(0, STONE, 4, tx);
            fromFree = handler.extract(1, STONE, 4, tx);
            tx.commit();
        }

        assertEquals(0, fromLocked);
        assertEquals(4, fromFree);
    }

    @Test
    void fabricViewSeesSlots() {
        var handler = new ItemStackHandler(3);
        handler.setStackInSlot(2, new ItemStack(Items.STONE, 7));

        assertEquals(3, handler.getSlotCount());
        assertEquals(7, handler.getSlot(2).getAmount());
        assertEquals(STONE, handler.getSlot(2).getResource());
    }
}
