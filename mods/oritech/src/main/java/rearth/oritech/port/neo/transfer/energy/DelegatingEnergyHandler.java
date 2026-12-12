package rearth.oritech.port.neo.transfer.energy;

import java.util.function.Supplier;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/** Передаёт все вызовы другому хранилищу энергии. */
public class DelegatingEnergyHandler implements EnergyHandler {
    protected final Supplier<EnergyHandler> delegate;

    public DelegatingEnergyHandler(EnergyHandler delegate) {
        this(() -> delegate);
    }

    public DelegatingEnergyHandler(Supplier<EnergyHandler> delegate) {
        this.delegate = delegate;
    }

    @Override
    public long getAmountAsLong() {
        return getDelegate().getAmountAsLong();
    }

    @Override
    public long getCapacityAsLong() {
        return getDelegate().getCapacityAsLong();
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        return getDelegate().insert(amount, transaction);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        return getDelegate().extract(amount, transaction);
    }

    public EnergyHandler getDelegate() {
        return delegate.get();
    }
}
