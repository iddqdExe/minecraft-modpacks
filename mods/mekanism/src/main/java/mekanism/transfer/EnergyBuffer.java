package mekanism.transfer;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/** Запас в FE хранится в long. Одна операция исходного EnergyHandler ограничена int. */
public final class EnergyBuffer extends SnapshotParticipant<Long> {
    private final LongSupplier capacity;
    private final Runnable changed;
    private long amount;

    public EnergyBuffer(LongSupplier capacity, Runnable changed) {
        this.capacity = capacity;
        this.changed = changed;
    }

    public long amount() { return amount; }
    public long capacity() { return capacity.getAsLong(); }
    public int room() { return (int) Math.clamp(capacity() - amount, 0L, Integer.MAX_VALUE); }

    // Конфигурация может уменьшить ёмкость. Оставляем старый заряд до его расходования.
    public void restore(long saved) { amount = Math.max(0, saved); }

    public boolean consume(int cost) {
        StoragePreconditions.notNegative(cost);
        if (amount < cost) return false;
        amount -= cost;
        return true;
    }

    public EnergyStorage input(BooleanSupplier enabled) {
        return new EnergyStorage() {
            @Override public boolean supportsInsertion() { return enabled.getAsBoolean(); }
            @Override public boolean supportsExtraction() { return false; }
            @Override public long getAmount() { return amount; }
            @Override public long getCapacity() { return capacity(); }
            @Override public long extract(long max, TransactionContext tx) {
                StoragePreconditions.notNegative(max);
                return 0;
            }

            @Override
            public long insert(long max, TransactionContext tx) {
                StoragePreconditions.notNegative(max);
                if (!supportsInsertion()) return 0;
                long accepted = Math.min(max, room());
                if (accepted > 0) {
                    updateSnapshots(tx);
                    amount += accepted;
                }
                return accepted;
            }
        };
    }

    @Override protected Long createSnapshot() { return amount; }
    @Override protected void readSnapshot(Long saved) { amount = saved; }
    @Override protected void onFinalCommit() { changed.run(); }
}
