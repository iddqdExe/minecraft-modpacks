package mekanism.port.neo.transfer.access;

import java.util.Objects;
import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.TransferPreconditions;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.TransactionContext;

/** Доступ к индексу хранилища; то, что не влезло в индекс, идёт в остальные индексы. */
class HandlerItemAccess implements ItemAccess {
    protected final ResourceHandler<ItemResource> handler;
    protected final int index;

    HandlerItemAccess(ResourceHandler<ItemResource> handler, int index) {
        Objects.checkIndex(index, handler.size());
        this.handler = handler;
        this.index = index;
    }

    @Override
    public ItemResource getResource() {
        return handler.getResource(index);
    }

    @Override
    public int getAmount() {
        return handler.getAmountAsInt(index);
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int inserted = handler.insert(index, resource, amount, transaction);
        if (inserted < amount) {
            inserted += handler.insert(resource, amount - inserted, transaction);
        }
        return inserted;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        return handler.extract(index, resource, amount, transaction);
    }
}
