package rearth.oritech.port.neo.transfer.energy;

import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/** Хранилище энергии (FE/RF) с транзакциями, как EnergyHandler NeoForge. */
public interface EnergyHandler {
    long getAmountAsLong();

    default int getAmountAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong());
    }

    long getCapacityAsLong();

    default int getCapacityAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong());
    }

    int insert(int amount, TransactionContext transaction);

    int extract(int amount, TransactionContext transaction);
}
