package owmii.powah.lib.logistics.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import org.junit.jupiter.api.Test;

/**
 * Энергия Powah участвует в транзакциях Fabric: отменённая транзакция возвращает запас как был.
 */
class EnergyTest {
    @Test
    void insertRespectsMaxReceiveAndCapacity() {
        var energy = Energy.create(1000, 100, 300);

        long inserted;
        try (var tx = Transaction.openOuter()) {
            inserted = energy.insertEnergy(500, tx);
            tx.commit();
        }

        assertEquals(300, inserted);
        assertEquals(300, energy.getStored());
    }

    @Test
    void extractRespectsMaxExtract() {
        var energy = Energy.create(1000, 100, 1000);
        energy.setStored(800);

        long extracted;
        try (var tx = Transaction.openOuter()) {
            extracted = energy.extractEnergy(500, tx);
            tx.commit();
        }

        assertEquals(100, extracted);
        assertEquals(700, energy.getStored());
    }

    @Test
    void amountsAboveIntRangeAreReportedExactly() {
        // Fabric и TR Energy работают с long; в NeoForge-версии суммы обрезались до int ещё до вызова
        var energy = Energy.create(10_000_000_000L);
        long moved = 3_000_000_000L;

        long inserted;
        long extracted;
        try (var tx = Transaction.openOuter()) {
            inserted = energy.insertEnergy(moved, tx);
            tx.commit();
        }
        assertEquals(moved, inserted);
        assertEquals(moved, energy.getStored());

        try (var tx = Transaction.openOuter()) {
            extracted = energy.extractEnergy(moved, tx);
            tx.commit();
        }
        assertEquals(moved, extracted);
        assertEquals(0, energy.getStored());
    }

    @Test
    void abortedTransactionRevertsEnergy() {
        var energy = Energy.create(1000);
        energy.setStored(600);

        try (var tx = Transaction.openOuter()) {
            energy.extractEnergy(400, tx);
            energy.insertEnergy(100, tx);
            tx.abort();
        }

        assertEquals(600, energy.getStored());
    }

    @Test
    void nestedAbortKeepsOuterChanges() {
        var energy = Energy.create(1000);

        try (var outer = Transaction.openOuter()) {
            energy.insertEnergy(200, outer);
            try (var inner = outer.openNested()) {
                energy.insertEnergy(300, inner);
                inner.abort();
            }
            outer.commit();
        }

        assertEquals(200, energy.getStored());
    }
}
