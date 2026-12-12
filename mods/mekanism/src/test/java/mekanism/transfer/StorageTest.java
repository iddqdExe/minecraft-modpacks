package mekanism.transfer;

import com.mojang.serialization.Lifecycle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import mekanism.TestBootstrap;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    private static ChemicalResource redstone, carbon;

    @BeforeAll
    static void setup() {
        TestBootstrap.init();
        var registry = new MappedRegistry<>(Chemical.KEY, Lifecycle.stable());
        for (String id : new String[] {"mekanism:redstone", "mekanism:carbon"}) {
            var key = Identifier.parse(id);
            Registry.register(registry, key, new Chemical.Basic(key, -1, -1, 0));
        }
        registry.freeze();
        redstone = ChemicalResource.of(registry.get(Identifier.parse("mekanism:redstone")).orElseThrow());
        carbon = ChemicalResource.of(registry.get(Identifier.parse("mekanism:carbon")).orElseThrow());
    }

    @Test
    void longCapacityAndPerOperationLimitSurviveNestedAbort() {
        var changes = new AtomicInteger();
        long capacity = (long) Integer.MAX_VALUE + 13;
        var buffer = new EnergyBuffer(() -> capacity, changes::incrementAndGet);
        var first = buffer.input(() -> true);
        var second = buffer.input(() -> true);
        try (var outer = Transaction.openOuter()) {
            assertEquals(Integer.MAX_VALUE, first.insert(Long.MAX_VALUE, outer));
            try (var nested = outer.openNested()) {
                assertEquals(13, second.insert(Long.MAX_VALUE, nested));
                assertEquals(capacity, buffer.amount());
            }
            assertEquals(13, buffer.room());
            assertEquals(13, first.insert(22, outer));
            assertEquals(0, second.extract(1, outer));
            assertEquals(0, changes.get());
            outer.commit();
        }
        assertEquals(1, changes.get());
        assertEquals(capacity, buffer.amount());
        assertTrue(buffer.consume(Integer.MAX_VALUE));
        assertFalse(buffer.consume(14));
        assertEquals(13, buffer.amount());
    }

    @Test
    void outerAbortCancelsInnerCommitEvenAfterSideCloses() {
        var enabled = new AtomicBoolean(true);
        var buffer = new EnergyBuffer(() -> 1000, () -> fail("Отменённая транзакция пометила блок изменённым"));
        var port = buffer.input(enabled::get);
        try (var outer = Transaction.openOuter()) {
            try (var nested = outer.openNested()) {
                assertEquals(1000, port.insert(1050, nested));
                nested.commit();
            }
            assertEquals(1000, buffer.amount());
        }
        assertEquals(0, buffer.amount());
        enabled.set(false);
        try (var tx = Transaction.openOuter()) {
            assertEquals(0, port.insert(1, tx));
            assertThrows(IllegalArgumentException.class, () -> port.insert(-1, tx));
        }
    }

    @Test
    void chemicalPortsShareCapacityAndRejectMixingAndOverdraw() {
        var changes = new AtomicInteger();
        var tank = new ChemicalTank(1000, chemical -> true, changes::incrementAndGet);
        var fill = tank.port(() -> true, () -> false);
        var drain = tank.port(() -> false, () -> true);
        try (var tx = Transaction.openOuter()) {
            assertEquals(10, fill.insert(redstone, 10, tx));
            assertEquals(0, fill.insert(carbon, 15, tx));
            assertEquals(0, fill.extract(redstone, 5, tx));
            assertEquals(0, drain.insert(redstone, 5, tx));
            assertEquals(990, fill.insert(redstone, Long.MAX_VALUE, tx));
            try (var inner = tx.openNested()) {
                assertEquals(1000, drain.extract(redstone, Long.MAX_VALUE, inner));
                assertTrue(tank.contents().isEmpty());
            }
            assertEquals(1000, tank.contents().amount());
            tx.commit();
        }
        assertEquals(1, changes.get());
        assertThrows(IllegalArgumentException.class, () -> tank.restore(redstone.toStack(1001)));
        assertThrows(IllegalArgumentException.class, () -> tank.consume(1001));
        assertEquals(redstone.toStack(1000), tank.contents());
    }
}
