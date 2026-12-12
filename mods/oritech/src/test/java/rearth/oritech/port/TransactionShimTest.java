package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import rearth.oritech.api.transfer.energy.DynamicEnergyStorage;
import rearth.oritech.port.neo.transfer.transaction.SnapshotJournal;
import rearth.oritech.port.neo.transfer.transaction.Transaction;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

class TransactionShimTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    /** Счётчик со снимками: пишет каждый onRootCommit. */
    private static final class Counter extends SnapshotJournal<Integer> {
        int value;
        final List<Integer> rootCommits = new ArrayList<>();

        void add(int delta, TransactionContext tx) {
            updateSnapshots(tx);
            value += delta;
        }

        @Override
        protected Integer createSnapshot() {
            return value;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            value = snapshot;
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            rootCommits.add(originalState);
        }
    }

    @Test
    void closeWithoutCommitRevertsEnergy() {
        var updates = new int[1];
        var storage = new DynamicEnergyStorage(1000, 100, 100, 0, () -> updates[0]++, false);
        try (var tx = Transaction.openRoot()) {
            assertEquals(100, storage.insert(500, tx));
            assertEquals(100, storage.getAmountAsLong());
        }
        assertEquals(0, storage.getAmountAsLong());
        assertEquals(0, updates[0], "откат не должен вызывать onUpdate");
    }

    @Test
    void commitKeepsEnergyAndNotifiesOnce() {
        var updates = new int[1];
        var storage = new DynamicEnergyStorage(1000, 100, 100, 0, () -> updates[0]++, false);
        try (var tx = Transaction.openRoot()) {
            storage.insert(60, tx);
            storage.insert(60, tx);
            tx.commit();
        }
        assertEquals(120, storage.getAmountAsLong());
        assertEquals(1, updates[0]);
    }

    @Test
    void nestedCommitThenOuterAbortReverts() {
        var counter = new Counter();
        try (var outer = Transaction.openRoot()) {
            counter.add(1, outer);
            try (var inner = Transaction.open(outer)) {
                counter.add(10, inner);
                inner.commit();
            }
            assertEquals(11, counter.value);
        }
        assertEquals(0, counter.value);
        assertEquals(List.of(), counter.rootCommits);
    }

    @Test
    void nestedAbortRevertsOnlyInnerChanges() {
        var counter = new Counter();
        try (var outer = Transaction.openRoot()) {
            counter.add(1, outer);
            try (var inner = Transaction.open(outer)) {
                counter.add(10, inner);
            }
            assertEquals(1, counter.value);
            outer.commit();
        }
        assertEquals(1, counter.value);
        assertEquals(List.of(0), counter.rootCommits);
    }

    @Test
    void changeOnlyInNestedTransactionReachesRootCommitWithOriginalState() {
        var counter = new Counter();
        counter.value = 5;
        try (var outer = Transaction.openRoot()) {
            try (var inner = Transaction.open(outer)) {
                counter.add(3, inner);
                inner.commit();
            }
            outer.commit();
        }
        assertEquals(8, counter.value);
        assertEquals(List.of(5), counter.rootCommits);
    }

    @Test
    void journalCanBeReusedAcrossRootTransactions() {
        var counter = new Counter();
        for (int i = 0; i < 3; i++) {
            try (var tx = Transaction.openRoot()) {
                counter.add(1, tx);
                tx.commit();
            }
        }
        assertEquals(3, counter.value);
        assertEquals(List.of(0, 1, 2), counter.rootCommits);
    }

    @Test
    void fabricOuterTransactionIsAcceptedByShim() {
        var counter = new Counter();
        try (var fabric = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            var context = TransactionContext.of(fabric);
            assertEquals(0, context.depth());
            counter.add(4, context);
            try (var nested = Transaction.open(context)) {
                assertEquals(1, nested.depth());
                counter.add(1, nested);
            }
            fabric.commit();
        }
        assertEquals(4, counter.value);
        assertEquals(List.of(0), counter.rootCommits);
    }

    @Test
    void openWithoutParentIsRoot() {
        try (var tx = Transaction.open(null)) {
            assertEquals(0, tx.depth());
        }
    }
}
