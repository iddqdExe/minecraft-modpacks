package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.api.transfer.fluid.SimpleFluidStorage;
import rearth.oritech.port.bridge.FluidBridge;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;

class FluidBridgeTest {
    private static FluidVariant WATER;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
        WATER = FluidVariant.of(Fluids.WATER);
    }

    @Test
    void oneMbIs81Droplets() {
        assertEquals(81, FluidBridge.DROPLETS_PER_MB);
        assertEquals(FluidConstants.BUCKET, 1000 * FluidBridge.DROPLETS_PER_MB);
    }

    @Test
    void bucketOfDropletsBecomesThousandMb() {
        var tank = new SimpleFluidStorage(8000, () -> {});
        var view = FluidBridge.toFabric(tank);
        try (var tx = Transaction.openOuter()) {
            assertEquals(FluidConstants.BUCKET, view.insert(WATER, FluidConstants.BUCKET, tx));
            tx.commit();
        }
        assertEquals(1000, tank.getAmount());
        assertEquals(Fluids.WATER, tank.getFluid());
    }

    @Test
    void partialMbIsNotAccepted() {
        var tank = new SimpleFluidStorage(8000, () -> {});
        var view = FluidBridge.toFabric(tank);
        try (var tx = Transaction.openOuter()) {
            assertEquals(0, view.insert(WATER, 80, tx));
            assertEquals(3 * 81, view.insert(WATER, 3 * 81 + 40, tx));
            tx.commit();
        }
        assertEquals(3, tank.getAmount());
    }

    @Test
    void viewReportsDroplets() {
        var tank = new SimpleFluidStorage(8000, () -> {});
        tank.set(0, FluidResource.of(Fluids.WATER), 500);
        var view = FluidBridge.toFabric(tank);
        assertEquals(500 * 81, view.getSlot(0).getAmount());
        assertEquals(8000 * 81, view.getSlot(0).getCapacity());
        assertEquals(WATER, view.getSlot(0).getResource());
        try (var tx = Transaction.openOuter()) {
            assertEquals(500 * 81, view.extract(WATER, FluidConstants.BUCKET, tx));
            tx.commit();
        }
        assertEquals(0, tank.getAmount());
    }

    @Test
    void foreignDropletStorageSeenInMb() {
        var foreign = SingleFluidStorage.withFixedCapacity(FluidConstants.BUCKET * 4, () -> {});
        var handler = FluidBridge.fromFabric(foreign);
        assertEquals(1, handler.size());
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(1000, handler.insert(FluidResource.of(Fluids.WATER), 1000, tx));
            tx.commit();
        }
        assertEquals(FluidConstants.BUCKET, foreign.amount);
        assertEquals(1000, handler.getAmountAsLong(0));
        assertEquals(4000, handler.getCapacityAsLong(0, FluidResource.of(Fluids.WATER)));
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(250, handler.extract(FluidResource.of(Fluids.WATER), 250, tx));
            tx.commit();
        }
        assertEquals(750 * 81, foreign.amount);
    }

    @Test
    void foreignRemainderBelowOneMbIsRoundedDown() {
        var foreign = SingleFluidStorage.withFixedCapacity(FluidConstants.BUCKET, () -> {});
        try (var tx = Transaction.openOuter()) {
            foreign.insert(WATER, 100, tx);
            tx.commit();
        }
        var handler = FluidBridge.fromFabric(foreign);
        assertEquals(1, handler.getAmountAsLong(0));
        try (var tx = rearth.oritech.port.neo.transfer.transaction.Transaction.openRoot()) {
            assertEquals(1, handler.extract(FluidResource.of(Fluids.WATER), 2, tx));
            tx.commit();
        }
        assertEquals(19, foreign.amount);
    }

    @Test
    void roundTripReturnsOriginalObjects() {
        var tank = new SimpleFluidStorage(1000, () -> {});
        assertSame(tank, FluidBridge.fromFabric(FluidBridge.toFabric(tank)));
        var foreign = SingleFluidStorage.withFixedCapacity(FluidConstants.BUCKET, () -> {});
        assertSame(foreign, FluidBridge.toFabric(FluidBridge.fromFabric(foreign)));
    }
}
