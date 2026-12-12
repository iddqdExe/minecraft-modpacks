package rearth.oritech.port.bridge;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.resource.Resource;

/** Хранилище Oritech, увиденное как хранилище Fabric со слотами. */
final class HandlerStorage<R extends Resource, V> implements SlottedStorage<V> {
    final ResourceHandler<R> handler;
    private final ResourceConverter<R, V> converter;

    HandlerStorage(ResourceHandler<R> handler, ResourceConverter<R, V> converter) {
        this.handler = handler;
        this.converter = converter;
    }

    private static rearth.oritech.port.neo.transfer.transaction.TransactionContext ctx(TransactionContext transaction) {
        return rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction);
    }

    private int units(long amount) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, amount) / converter.scale());
    }

    @Override
    public long insert(V resource, long maxAmount, TransactionContext transaction) {
        int units = units(maxAmount);
        var converted = converter.toResource(resource);
        if (units == 0 || converted.isEmpty()) {
            return 0;
        }
        return handler.insert(converted, units, ctx(transaction)) * converter.scale();
    }

    @Override
    public long extract(V resource, long maxAmount, TransactionContext transaction) {
        int units = units(maxAmount);
        var converted = converter.toResource(resource);
        if (units == 0 || converted.isEmpty()) {
            return 0;
        }
        return handler.extract(converted, units, ctx(transaction)) * converter.scale();
    }

    @Override
    public Iterator<StorageView<V>> iterator() {
        List<StorageView<V>> views = new ArrayList<>(handler.size());
        for (int index = 0; index < handler.size(); index++) {
            views.add(getSlot(index));
        }
        return views.iterator();
    }

    @Override
    public int getSlotCount() {
        return handler.size();
    }

    @Override
    public SingleSlotStorage<V> getSlot(int index) {
        return new Slot(index);
    }

    @Override
    public String toString() {
        return "HandlerStorage[" + handler + "]";
    }

    private final class Slot implements SingleSlotStorage<V> {
        private final int index;

        private Slot(int index) {
            this.index = index;
        }

        @Override
        public long insert(V resource, long maxAmount, TransactionContext transaction) {
            int units = units(maxAmount);
            var converted = converter.toResource(resource);
            if (units == 0 || converted.isEmpty()) {
                return 0;
            }
            return handler.insert(index, converted, units, ctx(transaction)) * converter.scale();
        }

        @Override
        public long extract(V resource, long maxAmount, TransactionContext transaction) {
            int units = units(maxAmount);
            var converted = converter.toResource(resource);
            if (units == 0 || converted.isEmpty()) {
                return 0;
            }
            return handler.extract(index, converted, units, ctx(transaction)) * converter.scale();
        }

        @Override
        public boolean isResourceBlank() {
            return handler.getResource(index).isEmpty() || handler.getAmountAsLong(index) <= 0;
        }

        @Override
        public V getResource() {
            return converter.toVariant(isResourceBlank() ? converter.emptyResource() : handler.getResource(index));
        }

        @Override
        public long getAmount() {
            return isResourceBlank() ? 0 : handler.getAmountAsLong(index) * converter.scale();
        }

        @Override
        public long getCapacity() {
            var resource = handler.getResource(index);
            return handler.getCapacityAsLong(index, resource) * converter.scale();
        }
    }
}
