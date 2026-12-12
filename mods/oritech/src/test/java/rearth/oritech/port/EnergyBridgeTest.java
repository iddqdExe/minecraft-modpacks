package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import org.junit.jupiter.api.Test;
import rearth.oritech.api.transfer.energy.DynamicEnergyStorage;
import rearth.oritech.port.bridge.EnergyBridge;
import team.reborn.energy.api.base.SimpleEnergyStorage;

class EnergyBridgeTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    private static DynamicEnergyStorage storage(long capacity, long maxInsert, long maxExtract, long amount) {
        return new DynamicEnergyStorage(capacity, maxInsert, maxExtract, amount, () -> {}, false);
    }

    @Test
    void fabricViewInsertRespectsMaxInsert() {
        var storage = storage(1000, 100, 50, 0);
        var view = EnergyBridge.toFabric(storage);
        try (var tx = Transaction.openOuter()) {
            assertEquals(100, view.insert(500, tx));
            tx.commit();
        }
        assertEquals(100, storage.getAmountAsLong());
        assertEquals(100, view.getAmount());
        assertEquals(1000, view.getCapacity());
    }

    @Test
    void fabricViewExtractRespectsMaxExtract() {
        var storage = storage(1000, 100, 50, 300);
        var view = EnergyBridge.toFabric(storage);
        try (var tx = Transaction.openOuter()) {
            assertEquals(50, view.extract(500, tx));
            tx.commit();
        }
        assertEquals(250, storage.getAmountAsLong());
    }

    @Test
    void fabricViewAbortReverts() {
        var storage = storage(1000, 100, 100, 0);
        var view = EnergyBridge.toFabric(storage);
        try (var tx = Transaction.openOuter()) {
            view.insert(80, tx);
        }
        assertEquals(0, storage.getAmountAsLong());
    }

    @Test
    void fabricViewClampsLongRequestsToInt() {
        var storage = storage(10_000_000_000L, Long.MAX_VALUE, Long.MAX_VALUE, 0);
        var view = EnergyBridge.toFabric(storage);
        try (var tx = Transaction.openOuter()) {
            assertEquals(Integer.MAX_VALUE, view.insert(Long.MAX_VALUE, tx));
            tx.commit();
        }
        assertEquals(Integer.MAX_VALUE, storage.getAmountAsLong());
    }

    @Test
    void foreignStorageSeenAsEnergyHandler() {
        var foreign = new SimpleEnergyStorage(1000, 100, 70);
        var handler = EnergyBridge.fromFabric(foreign);
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(100, handler.insert(300, tx));
            tx.commit();
        }
        assertEquals(100, foreign.amount);
        assertEquals(1000, handler.getCapacityAsLong());
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(70, handler.extract(300, tx));
        }
        assertEquals(100, foreign.amount);
    }

    @Test
    void roundTripReturnsOriginalObjects() {
        var storage = storage(1000, 100, 100, 0);
        assertSame(storage, EnergyBridge.fromFabric(EnergyBridge.toFabric(storage)));
        var foreign = new SimpleEnergyStorage(1000, 100, 100);
        assertSame(foreign, EnergyBridge.toFabric(EnergyBridge.fromFabric(foreign)));
    }
}
