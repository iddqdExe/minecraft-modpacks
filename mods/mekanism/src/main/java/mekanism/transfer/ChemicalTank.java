package mekanism.transfer;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/** Все стороны используют общий журнал транзакции. Проверяем сторону заново и для сохранённых ссылок. */
public final class ChemicalTank extends SnapshotParticipant<ChemicalStack> {
    private final int capacity;
    private final Predicate<ChemicalResource> filter;
    private final Runnable changed;
    private ChemicalStack stored = ChemicalStack.EMPTY;

    public ChemicalTank(int capacity, Predicate<ChemicalResource> filter, Runnable changed) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
        this.filter = filter;
        this.changed = changed;
    }

    public ChemicalStack contents() { return stored; }
    public ChemicalResource resource() { return stored.resource(); }
    public int room() { return capacity - stored.amount(); }

    public void restore(ChemicalStack stack) {
        if (stack.amount() > capacity) throw new IllegalArgumentException("Chemical tank overflow");
        stored = stack;
    }

    public void consume(int amount) {
        StoragePreconditions.notNegative(amount);
        stored = resource().toStack(stored.amount() - amount);
    }

    public Storage<ChemicalResource> port(BooleanSupplier input, BooleanSupplier output) {
        return new SingleSlotStorage<>() {
            @Override public ChemicalResource getResource() { return resource(); }
            @Override public long getCapacity() { return capacity; }
            @Override public long getAmount() { return stored.amount(); }
            @Override public boolean isResourceBlank() { return stored.isEmpty(); }
            @Override public boolean supportsInsertion() { return input.getAsBoolean(); }
            @Override public boolean supportsExtraction() { return output.getAsBoolean(); }

            @Override
            public long insert(ChemicalResource chemical, long max, TransactionContext tx) {
                StoragePreconditions.notNegative(max);
                if (chemical.isEmpty() || !supportsInsertion() || !filter.test(chemical)
                        || (!stored.isEmpty() && !chemical.equals(resource()))) return 0;
                int accepted = (int) Math.min(max, room());
                if (accepted > 0) {
                    updateSnapshots(tx);
                    stored = chemical.toStack(stored.amount() + accepted);
                }
                return accepted;
            }

            @Override
            public long extract(ChemicalResource chemical, long max, TransactionContext tx) {
                StoragePreconditions.notNegative(max);
                if (!supportsExtraction() || stored.isEmpty() || !chemical.equals(resource())) return 0;
                int taken = (int) Math.min(max, stored.amount());
                if (taken > 0) {
                    updateSnapshots(tx);
                    consume(taken);
                }
                return taken;
            }
        };
    }

    @Override protected ChemicalStack createSnapshot() { return stored; }
    @Override protected void readSnapshot(ChemicalStack snapshot) { stored = snapshot; }
    @Override protected void onFinalCommit() { changed.run(); }
}
