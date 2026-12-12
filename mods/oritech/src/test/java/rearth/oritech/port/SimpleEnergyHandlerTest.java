package rearth.oritech.port;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.port.neo.transfer.energy.SimpleEnergyHandler;
import rearth.oritech.port.neo.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimpleEnergyHandlerTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    private static final class Tracking extends SimpleEnergyHandler {
        final List<Integer> changes = new ArrayList<>();

        Tracking(int capacity, int maxInsert, int maxExtract, int energy) {
            super(capacity, maxInsert, maxExtract, energy);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            changes.add(previousAmount);
        }
    }

    @Test
    void insertRespectsRateAndCapacity() {
        var handler = new Tracking(1000, 300, 0, 800);
        try (var tx = Transaction.openRoot()) {
            assertEquals(200, handler.insert(500, tx));
            tx.commit();
        }
        assertEquals(1000, handler.getAmountAsLong());
        assertEquals(List.of(800), handler.changes);

        var empty = new Tracking(1000, 300, 0, 0);
        try (var tx = Transaction.openRoot()) {
            assertEquals(300, empty.insert(500, tx));
            tx.commit();
        }
        assertEquals(300, empty.getAmountAsLong());
    }

    @Test
    void extractRespectsRateAndStored() {
        var handler = new Tracking(1000, 0, 50, 30);
        try (var tx = Transaction.openRoot()) {
            assertEquals(30, handler.extract(500, tx));
            tx.commit();
        }
        assertEquals(0, handler.getAmountAsLong());

        var limited = new Tracking(1000, 0, 50, 500);
        try (var tx = Transaction.openRoot()) {
            assertEquals(50, limited.extract(500, tx));
            tx.commit();
        }
        assertEquals(450, limited.getAmountAsLong());
    }

    @Test
    void abortRevertsWithoutNotification() {
        var handler = new Tracking(1000, 1000, 1000, 100);
        try (var tx = Transaction.openRoot()) {
            assertEquals(400, handler.insert(400, tx));
            assertEquals(500, handler.getAmountAsLong());
        }
        assertEquals(100, handler.getAmountAsLong());
        assertEquals(List.of(), handler.changes);
    }

    @Test
    void nestedCommitNotifiesOnceOnRootCommit() {
        var handler = new Tracking(1000, 1000, 1000, 100);
        try (var root = Transaction.openRoot()) {
            try (var nested = Transaction.open(root)) {
                handler.insert(50, nested);
                nested.commit();
            }
            handler.extract(20, root);
            assertEquals(List.of(), handler.changes);
            root.commit();
        }
        assertEquals(130, handler.getAmountAsLong());
        assertEquals(List.of(100), handler.changes);
    }
}
