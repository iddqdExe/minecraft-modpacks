package owmii.powah.lib.logistics.fluid;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Однослотовый бак Powah. Внутри мода объём считается в миллибакетах (1 ведро = 1000), как в оригинале:
 * конфиги и data maps не меняются. Fabric считает жидкость в каплях (1 ведро = 81000), поэтому наружу
 * бак отдаётся через {@link #asFabricStorage()}, который переводит единицы. Неполный миллибакет не принимается.
 */
public class Tank extends SnapshotParticipant<ResourceAmount<FluidVariant>> {
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    private final int capacity;
    private final SingleSlotStorage<FluidVariant> fabricStorage = new FabricView();
    private FluidVariant fluid = FluidVariant.blank();
    private int amount;
    private Predicate<FluidVariant> validator;
    private Runnable changed = () -> {
    };

    public Tank(int capacity) {
        this(capacity, _ -> true);
    }

    public Tank(int capacity, Predicate<FluidVariant> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    public int getCapacity() {
        return capacity;
    }

    /** Жидкость в баке; пустой вариант, если бак пуст. */
    public FluidVariant getFluid() {
        return fluid;
    }

    public int getFluidAmount() {
        return amount;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public void setValidator(Predicate<FluidVariant> validator) {
        this.validator = validator;
    }

    public void setChange(Runnable changed) {
        this.changed = changed;
    }

    public boolean isValid(FluidVariant fluid) {
        return !fluid.isBlank() && validator.test(fluid);
    }

    /** Заливает до {@code maxMb} миллибакетов, возвращает принятое. */
    public int insert(FluidVariant fluid, int maxMb, TransactionContext tx) {
        if (maxMb <= 0 || !isValid(fluid) || (amount > 0 && !this.fluid.equals(fluid))) {
            return 0;
        }
        int inserted = Math.min(maxMb, capacity - amount);
        if (inserted > 0) {
            updateSnapshots(tx);
            this.fluid = fluid;
            this.amount += inserted;
        }
        return inserted;
    }

    /** Сливает до {@code maxMb} миллибакетов указанной жидкости, возвращает слитое. */
    public int extract(FluidVariant fluid, int maxMb, TransactionContext tx) {
        if (maxMb <= 0 || amount <= 0 || !this.fluid.equals(fluid)) {
            return 0;
        }
        int extracted = Math.min(maxMb, amount);
        updateSnapshots(tx);
        this.amount -= extracted;
        if (this.amount == 0) {
            this.fluid = FluidVariant.blank();
        }
        return extracted;
    }

    /** Сливает до {@code maxMb} миллибакетов того, что в баке, в своей транзакции. Для логики машин. */
    public int drain(int maxMb) {
        try (var tx = Transaction.openOuter()) {
            int drained = extract(fluid, maxMb, tx);
            tx.commit();
            return drained;
        }
    }

    /** Бак в единицах Fabric (капли) — для FluidStorage.SIDED, вёдер и труб других модов. */
    public SingleSlotStorage<FluidVariant> asFabricStorage() {
        return fabricStorage;
    }

    public void serialize(ValueOutput output) {
        if (!isEmpty()) {
            output.store("fluid", FluidVariant.CODEC, fluid);
            output.putInt("amount", amount);
        }
    }

    public void deserialize(ValueInput input) {
        this.fluid = input.read("fluid", FluidVariant.CODEC).orElse(FluidVariant.blank());
        this.amount = this.fluid.isBlank() ? 0 : Math.min(capacity, input.getIntOr("amount", 0));
        if (this.amount <= 0) {
            this.fluid = FluidVariant.blank();
            this.amount = 0;
        }
    }

    @Override
    protected ResourceAmount<FluidVariant> createSnapshot() {
        return new ResourceAmount<>(fluid, amount);
    }

    @Override
    protected void readSnapshot(ResourceAmount<FluidVariant> snapshot) {
        this.fluid = snapshot.resource();
        this.amount = (int) snapshot.amount();
    }

    @Override
    protected void onFinalCommit() {
        changed.run();
    }

    private final class FabricView implements SingleSlotStorage<FluidVariant> {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext tx) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            return Tank.this.insert(resource, toMb(maxAmount), tx) * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            return Tank.this.extract(resource, toMb(maxAmount), tx) * DROPLETS_PER_MB;
        }

        @Override
        public boolean isResourceBlank() {
            return Tank.this.isEmpty();
        }

        @Override
        public FluidVariant getResource() {
            return fluid;
        }

        @Override
        public long getAmount() {
            return amount * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            return capacity * DROPLETS_PER_MB;
        }

        private static int toMb(long droplets) {
            return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB);
        }
    }
}
