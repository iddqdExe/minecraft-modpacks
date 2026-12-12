package mekanism.transfer;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import mekanism.api.AutomationType;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.resource.IMekanismResourceHandler;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.holder.container.IContainerHolder;
import mekanism.common.capabilities.proxy.ProxyResourceHandler;
import mekanism.port.bridge.ChemicalBridge;
import mekanism.port.bridge.EnergyBridge;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static mekanism.TestChemicals.*;
import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    private static ChemicalResource redstone, carbon;
    private static RegistryAccess access;

    @BeforeAll
    static void setup() {
        access = world(-1);
        redstone = resource(access, REDSTONE);
        carbon = resource(access, CARBON);
    }

    @Test
    void safeTransactionFollowsNestedFabricScopeInsideAdapter() {
        var buffer = BasicEnergyContainer.create(1000, _ -> true, _ -> true, null);
        try (var root = mekanism.port.neo.transfer.transaction.Transaction.openRoot()) {
            try (var foreign = root.fabric().openNested()) {
                try (var inner = mekanism.common.lib.transaction.TransactionHelper.openTransactionSafe()) {
                    assertEquals(foreign.nestingDepth() + 1, inner.depth());
                    assertEquals(12, buffer.insert(12, inner, AutomationType.INTERNAL));
                    inner.commit();
                }
                assertEquals(12, buffer.getAmountAsLong());
            }
            assertEquals(0, buffer.getAmountAsLong());
            assertSame(root, mekanism.port.neo.transfer.transaction.Transaction.getCurrentOpenedTransaction());
            root.commit();
        }
    }

    @Test
    void safeTransactionJoinsForeignFabricTransaction() {
        var buffer = BasicEnergyContainer.create(1000, _ -> true, _ -> true, null);
        try (var outer = Transaction.openOuter()) {
            try (var nested = mekanism.common.lib.transaction.TransactionHelper.openTransactionSafe()) {
                assertEquals(outer.nestingDepth() + 1, nested.depth());
                assertEquals(12, buffer.insert(12, nested, AutomationType.INTERNAL));
                nested.commit();
            }
            assertEquals(12, buffer.getAmountAsLong());
        }
        assertEquals(0, buffer.getAmountAsLong());
        assertNull(mekanism.port.neo.transfer.transaction.Transaction.getCurrentOpenedTransaction());
    }

    @Test
    void longCapacityAndPerOperationLimitSurviveNestedAbort() {
        var changes = new AtomicInteger();
        long capacity = (long) Integer.MAX_VALUE + 13;
        var buffer = BasicEnergyContainer.create(capacity, AutomationType::isInternal, _ -> true, changes::incrementAndGet);
        var first = EnergyBridge.toFabric(buffer);
        var second = EnergyBridge.toFabric(buffer);
        try (var outer = Transaction.openOuter()) {
            assertEquals(Integer.MAX_VALUE, first.insert(Long.MAX_VALUE, outer));
            try (var nested = outer.openNested()) {
                assertEquals(13, second.insert(Long.MAX_VALUE, nested));
                assertEquals(capacity, buffer.getAmountAsLong());
            }
            assertEquals(13, buffer.getNeededAsLong());
            assertEquals(13, first.insert(22, outer));
            assertEquals(0, second.extract(1, outer));
            assertEquals(0, changes.get());
            outer.commit();
        }
        assertEquals(1, changes.get());
        assertEquals(capacity, buffer.getAmountAsLong());
        try (var tx = Transaction.openOuter()) {
            assertEquals(Integer.MAX_VALUE, buffer.extract(Integer.MAX_VALUE, TransactionContext.of(tx), AutomationType.INTERNAL));
            tx.commit();
        }
        // Нехватка на операцию. Оригинальный контейнер возвращает доступную часть, транзакция откатывается.
        try (var tx = Transaction.openOuter()) {
            assertEquals(13, buffer.extract(14, TransactionContext.of(tx), AutomationType.INTERNAL));
        }
        assertEquals(13, buffer.getAmountAsLong());
    }

    @Test
    void outerAbortCancelsInnerCommitEvenAfterSideCloses() {
        var enabled = new AtomicBoolean(true);
        var buffer = BasicEnergyContainer.create(1000, AutomationType::isInternal, _ -> enabled.get(),
                () -> fail("Отменённая транзакция пометила блок изменённым"));
        var port = EnergyBridge.toFabric(buffer);
        try (var outer = Transaction.openOuter()) {
            try (var nested = outer.openNested()) {
                assertEquals(1000, port.insert(1050, nested));
                nested.commit();
            }
            assertEquals(1000, buffer.getAmountAsLong());
        }
        assertEquals(0, buffer.getAmountAsLong());
        enabled.set(false);
        try (var tx = Transaction.openOuter()) {
            assertEquals(0, port.insert(1, tx));
            assertThrows(IllegalArgumentException.class, () -> port.insert(-1, tx));
        }
    }

    @Test
    void chemicalPortsShareCapacityAndRejectMixingAndOverdraw() {
        var changes = new AtomicInteger();
        var tank = BasicChemicalTank.createAllValid(1000, changes::incrementAndGet);
        IMekanismResourceHandler<ChemicalResource, IChemicalTank> handler = () -> List.of(tank);
        var sides = new IContainerHolder<IChemicalTank>() {
            @Override public List<IChemicalTank> getContainers(Direction side) { return handler.getContainers(); }
            @Override public boolean canInsert(Direction side) { return side == Direction.NORTH; }
            @Override public boolean canExtract(Direction side) { return side == Direction.SOUTH; }
        };
        var fill = ChemicalBridge.toFabric(new ProxyResourceHandler<>(handler, Direction.NORTH, sides));
        var drain = ChemicalBridge.toFabric(new ProxyResourceHandler<>(handler, Direction.SOUTH, sides));
        try (var tx = Transaction.openOuter()) {
            assertEquals(10, fill.insert(redstone, 10, tx));
            assertEquals(0, fill.insert(carbon, 15, tx));
            assertEquals(0, fill.extract(redstone, 5, tx));
            assertEquals(0, drain.insert(redstone, 5, tx));
            assertEquals(990, fill.insert(redstone, Long.MAX_VALUE, tx));
            try (var inner = tx.openNested()) {
                assertEquals(1000, drain.extract(redstone, Long.MAX_VALUE, inner));
                assertTrue(tank.asStack().isEmpty());
            }
            assertEquals(1000, tank.amountAsLong());
            tx.commit();
        }
        assertEquals(1, changes.get());
        assertThrows(IllegalArgumentException.class, () -> tank.setContents(redstone, tank.amountAsLong() - 1001, null));
        assertEquals(redstone.toStack(1000), tank.resource().toStack(tank.amountAsInt()));
    }

    @Test
    void reducedTankCapacityPreservesSavedExcessAndAllowsDraining() {
        var tank = BasicChemicalTank.createAllValid(1000, null);
        var oversized = BasicChemicalTank.createAllValid(1001, null);
        oversized.setContents(redstone, 1001, null);
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        oversized.serialize(out);
        var in = TagValueInput.create(ProblemReporter.DISCARDING, access, out.buildResult());
        tank.deserialize(in);
        assertEquals(redstone.toStack(1001), tank.resource().toStack(tank.amountAsInt()));
        try (var tx = Transaction.openOuter()) {
            assertEquals(0, tank.insert(redstone, 1, TransactionContext.of(tx), AutomationType.INTERNAL));
            assertEquals(1, tank.extract(redstone, 1, TransactionContext.of(tx), AutomationType.INTERNAL));
            tx.commit();
        }
        assertEquals(1000, tank.amountAsLong());
    }
}
