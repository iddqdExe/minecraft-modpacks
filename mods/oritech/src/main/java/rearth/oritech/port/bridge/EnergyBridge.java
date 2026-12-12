package rearth.oritech.port.bridge;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import rearth.oritech.port.neo.transfer.energy.EnergyHandler;
import team.reborn.energy.api.EnergyStorage;

/** Мост энергии: EnergyHandler (int) ↔ EnergyStorage Team Reborn (long). Запросы больше int урезаются. */
public final class EnergyBridge {
    private EnergyBridge() {
    }

    public static EnergyStorage toFabric(EnergyHandler handler) {
        if (handler instanceof FromFabric wrapper) {
            return wrapper.storage();
        }
        return new ToFabric(handler);
    }

    public static EnergyHandler fromFabric(EnergyStorage storage) {
        if (storage instanceof ToFabric wrapper) {
            return wrapper.handler();
        }
        return new FromFabric(storage);
    }

    private static int clamp(long amount) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, amount));
    }

    record ToFabric(EnergyHandler handler) implements EnergyStorage {
        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            return handler.insert(clamp(maxAmount), rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction));
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            return handler.extract(clamp(maxAmount), rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction));
        }

        @Override
        public long getAmount() {
            return handler.getAmountAsLong();
        }

        @Override
        public long getCapacity() {
            return handler.getCapacityAsLong();
        }
    }

    record FromFabric(EnergyStorage storage) implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return storage.getAmount();
        }

        @Override
        public long getCapacityAsLong() {
            return storage.getCapacity();
        }

        @Override
        public int insert(int amount, rearth.oritech.port.neo.transfer.transaction.TransactionContext transaction) {
            return clamp(storage.insert(amount, transaction));
        }

        @Override
        public int extract(int amount, rearth.oritech.port.neo.transfer.transaction.TransactionContext transaction) {
            return clamp(storage.extract(amount, transaction));
        }
    }
}
