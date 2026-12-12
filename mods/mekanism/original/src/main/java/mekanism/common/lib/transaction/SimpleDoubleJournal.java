package mekanism.common.lib.transaction;

import mekanism.port.neo.transfer.transaction.SnapshotJournal;
import mekanism.port.neo.transfer.transaction.TransactionContext;

public class SimpleDoubleJournal extends SnapshotJournal<Double> {

    public double value;

    public SimpleDoubleJournal() {
    }

    public SimpleDoubleJournal(double value) {
        this.value = value;
    }

    public void set(double value, TransactionContext transaction) {
        if (this.value != value) {
            updateSnapshots(transaction);
            this.value = value;
        }
    }

    @Override
    protected Double createSnapshot() {
        return value;
    }

    @Override
    protected void revertToSnapshot(Double snapshot) {
        this.value = snapshot;
    }
}