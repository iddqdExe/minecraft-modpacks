package rearth.oritech.port.neo.transfer.energy;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import rearth.oritech.port.neo.common.util.ValueIOSerializable;
import rearth.oritech.port.neo.transfer.TransferPreconditions;
import rearth.oritech.port.neo.transfer.transaction.SnapshotJournal;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/** Простое хранилище энергии с ёмкостью и лимитами, как SimpleEnergyHandler NeoForge. */
public class SimpleEnergyHandler implements EnergyHandler, ValueIOSerializable {
    protected int energy;
    protected final int capacity;
    protected final int maxInsert;
    protected final int maxExtract;
    private final Journal journal = new Journal();

    public SimpleEnergyHandler(int capacity) {
        this(capacity, capacity, capacity, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxTransfer) {
        this(capacity, maxTransfer, maxTransfer, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        this(capacity, maxInsert, maxExtract, 0);
    }

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract, int energy) {
        TransferPreconditions.checkNonNegative(capacity);
        TransferPreconditions.checkNonNegative(maxInsert);
        TransferPreconditions.checkNonNegative(maxExtract);
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    @Override
    public void serialize(ValueOutput output) {
        output.putInt("energy", energy);
    }

    @Override
    public void deserialize(ValueInput input) {
        energy = Math.max(0, Math.min(capacity, input.getIntOr("energy", 0)));
    }

    public void set(int amount) {
        int previous = energy;
        energy = Math.max(0, Math.min(capacity, amount));
        if (previous != energy) {
            onEnergyChanged(previous);
        }
    }

    protected void onEnergyChanged(int previousAmount) {
    }

    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int inserted = Math.min(Math.min(maxInsert, amount), capacity - energy);
        if (inserted > 0) {
            journal.updateSnapshots(transaction);
            energy += inserted;
            return inserted;
        }
        return 0;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int extracted = Math.min(Math.min(maxExtract, amount), energy);
        if (extracted > 0) {
            journal.updateSnapshots(transaction);
            energy -= extracted;
            return extracted;
        }
        return 0;
    }

    private final class Journal extends SnapshotJournal<Integer> {
        @Override
        protected Integer createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            energy = snapshot;
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            if (originalState != energy) {
                onEnergyChanged(originalState);
            }
        }
    }
}
