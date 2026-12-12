package owmii.powah.lib.logistics.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;
import owmii.powah.test.TestBootstrap;

/**
 * Бак Powah считает в миллибакетах, Fabric — в каплях (81000 на ведро).
 * Перевод только на границе {@link Tank#asFabricStorage()}.
 */
class TankTest {
    static {
        TestBootstrap.init();
    }

    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

    private static long insertDroplets(Storage<FluidVariant> storage, FluidVariant fluid, long droplets) {
        try (var tx = Transaction.openOuter()) {
            long inserted = storage.insert(fluid, droplets, tx);
            tx.commit();
            return inserted;
        }
    }

    @Test
    void bucketThroughFabricStorageStoresThousandMillibuckets() {
        var tank = new Tank(5000);

        long inserted = insertDroplets(tank.asFabricStorage(), LAVA, FluidConstants.BUCKET);

        assertEquals(FluidConstants.BUCKET, inserted);
        assertEquals(1000, tank.getFluidAmount());
        assertEquals(LAVA, tank.getFluid());
    }

    @Test
    void extractThroughFabricStorageReturnsDroplets() {
        var tank = new Tank(5000);
        insertDroplets(tank.asFabricStorage(), LAVA, FluidConstants.BUCKET);

        long extracted;
        try (var tx = Transaction.openOuter()) {
            extracted = tank.asFabricStorage().extract(LAVA, FluidConstants.BUCKET, tx);
            tx.commit();
        }

        assertEquals(FluidConstants.BUCKET, extracted);
        assertTrue(tank.isEmpty());
    }

    @Test
    void partialMillibucketIsNotAccepted() {
        var tank = new Tank(5000);

        long inserted = insertDroplets(tank.asFabricStorage(), LAVA, 100);

        assertEquals(81, inserted);
        assertEquals(1, tank.getFluidAmount());
    }

    @Test
    void abortedTransactionLeavesTankUnchanged() {
        var tank = new Tank(5000);
        insertDroplets(tank.asFabricStorage(), LAVA, FluidConstants.BUCKET);

        try (var tx = Transaction.openOuter()) {
            tank.asFabricStorage().extract(LAVA, FluidConstants.BUCKET, tx);
            tx.abort();
        }

        assertEquals(1000, tank.getFluidAmount());
    }

    @Test
    void validatorRejectsFluid() {
        var tank = new Tank(5000, fluid -> fluid.isOf(Fluids.LAVA));

        long inserted = insertDroplets(tank.asFabricStorage(), WATER, FluidConstants.BUCKET);

        assertEquals(0, inserted);
        assertTrue(tank.isEmpty());
    }

    @Test
    void capacityLimitsInsert() {
        var tank = new Tank(1500);

        long inserted = insertDroplets(tank.asFabricStorage(), LAVA, 2 * FluidConstants.BUCKET);

        assertEquals(1500 * Tank.DROPLETS_PER_MB, inserted);
        assertEquals(1500, tank.getFluidAmount());
    }

    @Test
    void otherFluidIsNotMixedIn() {
        var tank = new Tank(5000);
        insertDroplets(tank.asFabricStorage(), LAVA, FluidConstants.BUCKET);

        long inserted = insertDroplets(tank.asFabricStorage(), WATER, FluidConstants.BUCKET);

        assertEquals(0, inserted);
        assertEquals(LAVA, tank.getFluid());
    }

    @Test
    void drainRemovesMillibucketsAndNotifies() {
        var changes = new int[1];
        var tank = new Tank(5000);
        tank.setChange(() -> changes[0]++);
        insertDroplets(tank.asFabricStorage(), LAVA, FluidConstants.BUCKET);
        int before = changes[0];

        int drained = tank.drain(250);

        assertEquals(250, drained);
        assertEquals(750, tank.getFluidAmount());
        assertEquals(before + 1, changes[0]);
    }
}
