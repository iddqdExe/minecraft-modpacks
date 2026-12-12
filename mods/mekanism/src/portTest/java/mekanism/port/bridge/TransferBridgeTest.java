package mekanism.port.bridge;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import mekanism.port.neo.transfer.energy.SimpleEnergyHandler;
import mekanism.port.neo.transfer.resource.Resource;
import mekanism.port.neo.transfer.transaction.RootCommitJournal;
import mekanism.port.neo.transfer.transaction.Transaction;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransferBridgeTest {
    @AfterEach
    void contextReleased() {
        assertNull(Transaction.getCurrentOpenedTransaction());
    }

    @Test
    void abortOfFabricParentRollsBackCommittedNestedTransfers() {
        var notifications = new AtomicInteger();
        var handler = new SimpleEnergyHandler(1_000) {
            @Override
            public int insert(int amount, TransactionContext tx) {
                assertSame(tx, Transaction.getCurrentOpenedTransaction());
                try (var simulation = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
                    assertSame(simulation, Transaction.getCurrentOpenedTransaction());
                    assertTrue(super.insert(amount, simulation) > 0);
                }
                assertSame(tx, Transaction.getCurrentOpenedTransaction());
                return super.insert(amount, tx);
            }

            @Override
            protected void onEnergyChanged(int previous) {
                notifications.incrementAndGet();
            }
        };
        var storage = EnergyBridge.toFabric(handler);
        assertSame(handler, EnergyBridge.fromFabric(storage));
        try (var outer = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            assertEquals(123, storage.insert(123, outer));
            assertEquals(TransactionContext.of(outer), Transaction.getCurrentOpenedTransaction());
            try (var nested = outer.openNested()) {
                assertEquals(877, storage.insert(Long.MAX_VALUE, nested));
                nested.commit();
            }
            assertEquals(1_000, storage.getAmount());
        }
        assertEquals(0, storage.getAmount());
        assertEquals(0, notifications.get());
    }

    @Test
    void rootNotifiesOnceAcrossMixedCommitsAndRollbacks() {
        var previousValues = new ArrayList<Integer>();
        var handler = new SimpleEnergyHandler(1_000, 500, 300, 150) {
            @Override protected void onEnergyChanged(int previous) {
                previousValues.add(previous);
            }
        };
        var effects = new AtomicInteger();
        var journal = new RootCommitJournal(effects::incrementAndGet);
        try (var tx = Transaction.openRoot()) {
            for (int i = 0; i < 2; i++) {
                try (var child = Transaction.open(tx)) {
                    assertEquals(500, handler.insert(1_000, child));
                    journal.updateSnapshots(child);
                    if (i == 1) child.commit();
                }
                assertSame(tx, Transaction.getCurrentOpenedTransaction());
            }
            assertEquals(650, handler.getAmountAsLong());
            assertEquals(300, handler.extract(650, tx));
            journal.updateSnapshots(tx);
            assertTrue(previousValues.isEmpty());
            assertEquals(0, effects.get());
            tx.commit();
        }
        assertEquals(350, handler.getAmountAsLong());
        assertEquals(java.util.List.of(150), previousValues);
        assertEquals(1, effects.get());
    }

    @Test
    void scopeSurvivesRejectedAmountsAndExceptions() {
        var storage = EnergyBridge.toFabric(new SimpleEnergyHandler(Integer.MAX_VALUE));
        try (var tx = Transaction.openRoot()) {
            assertThrows(IllegalArgumentException.class, () -> storage.insert(-1, tx.fabric()));
            assertThrows(IllegalArgumentException.class, () -> storage.extract(-1, tx.fabric()));
            assertThrows(IllegalStateException.class, () -> Transaction.withContext(tx.fabric(), scoped -> {
                assertSame(scoped, Transaction.getCurrentOpenedTransaction());
                throw new IllegalStateException("Отказ внешнего хранилища");
            }));
            assertSame(tx, Transaction.getCurrentOpenedTransaction());
            assertEquals(Integer.MAX_VALUE, storage.insert(Long.MAX_VALUE, tx));
            assertEquals(0, storage.insert(1, tx));
            assertEquals(Integer.MAX_VALUE, storage.extract(Long.MAX_VALUE, tx));
            tx.commit();
        }
        assertEquals(0, storage.getAmount());
    }

    @Test
    void fabricRemainderIsNeitherLostNorDuplicated() {
        // Один миллибакет соответствует 81 капле. Бак изначально вмещает две целые порции и остаток.
        var external = new DropletTank(180);
        var handler = new StorageHandler<>(external, DROPLETS);
        try (var tx = Transaction.openRoot()) {
            assertEquals(2, handler.insert(Token.FLUID, 3, tx));
            assertEquals(162, external.getAmount());
            assertEquals(0, handler.insert(0, Token.FLUID, 1, tx));
            assertEquals(18, external.insert(Token.FLUID, 18, tx));
            try (var probe = Transaction.open(tx)) {
                assertEquals(2, handler.extract(Token.FLUID, 3, probe));
                assertEquals(18, external.getAmount());
            }
            assertEquals(180, external.getAmount());
            assertEquals(2, handler.extract(0, Token.FLUID, 3, tx));
            tx.commit();
        }
        assertEquals(18, external.getAmount());
        assertEquals(0, handler.getAmountAsLong(0));
        assertTrue(handler.getResource(0).isEmpty());
    }

    @Test
    void nestedExternalStorageSeesTheActiveMekanismScope() {
        var external = new DropletTank(81) {
            @Override
            public long insert(Token token, long max, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
                var active = Transaction.getCurrentOpenedTransaction();
                assertNotNull(active);
                assertEquals(tx.nestingDepth(), active.depth());
                try (var nested = Transaction.open(active)) {
                    assertEquals(81, super.insert(token, max, nested));
                }
                return super.insert(token, max, tx);
            }
        };
        var handler = new StorageHandler<>(external, DROPLETS);
        try (var root = Transaction.openRoot()) {
            assertEquals(1, handler.insert(Token.FLUID, 1, root));
            assertSame(root, Transaction.getCurrentOpenedTransaction());
            assertEquals(81, external.getAmount());
        }
        assertEquals(0, external.getAmount());
    }

    private enum Token implements Resource {
        EMPTY, FLUID;
        @Override public boolean isEmpty() { return this == EMPTY; }
    }

    private static final ResourceConverter<Token, Token> DROPLETS = new ResourceConverter<>() {
        @Override public Token toVariant(Token resource) { return resource; }
        @Override public Token toResource(Token variant) { return variant; }
        @Override public Token emptyResource() { return Token.EMPTY; }
        @Override public long scale() { return FluidBridge.DROPLETS_PER_MB; }
    };

    private static class DropletTank extends SnapshotParticipant<Long> implements SingleSlotStorage<Token> {
        private final long capacity;
        private long amount;

        DropletTank(long capacity) { this.capacity = capacity; }
        @Override public boolean isResourceBlank() { return amount == 0; }
        @Override public Token getResource() { return isResourceBlank() ? Token.EMPTY : Token.FLUID; }
        @Override public long getAmount() { return amount; }
        @Override public long getCapacity() { return capacity; }
        @Override protected Long createSnapshot() { return amount; }
        @Override protected void readSnapshot(Long snapshot) { amount = snapshot; }

        @Override
        public long insert(Token token, long max, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
            assertEquals(Token.FLUID, token);
            updateSnapshots(tx);
            long accepted = Math.min(max, capacity - amount);
            amount += accepted;
            return accepted;
        }

        @Override
        public long extract(Token token, long max, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
            assertEquals(Token.FLUID, token);
            updateSnapshots(tx);
            long extracted = Math.min(max, amount);
            amount -= extracted;
            return extracted;
        }
    }
}
