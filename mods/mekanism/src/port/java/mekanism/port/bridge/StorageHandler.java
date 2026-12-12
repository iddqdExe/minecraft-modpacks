package mekanism.port.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import mekanism.port.neo.transfer.transaction.Transaction;
import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.TransferPreconditions;
import mekanism.port.neo.transfer.resource.Resource;
import mekanism.port.neo.transfer.transaction.TransactionContext;

/**
 * Хранилище Fabric, увиденное как хранилище Mekanism. Индексы — слоты {@link SlottedStorage} или виды хранилища
 * в порядке обхода. Операции проходят только целыми единицами Mekanism: остаток капель меньше 1 mB не двигаем.
 */
final class StorageHandler<R extends Resource, V> implements ResourceHandler<R> {
    final Storage<V> storage;
    private final ResourceConverter<R, V> converter;

    StorageHandler(Storage<V> storage, ResourceConverter<R, V> converter) {
        this.storage = storage;
        this.converter = converter;
    }

    private List<? extends StorageView<V>> views() {
        if (storage instanceof SlottedStorage<V> slotted) {
            return slotted.getSlots();
        }
        List<StorageView<V>> views = new ArrayList<>();
        storage.iterator().forEachRemaining(views::add);
        return views;
    }

    private StorageView<V> view(int index) {
        if (storage instanceof SlottedStorage<V> slotted) {
            Objects.checkIndex(index, slotted.getSlotCount());
            return slotted.getSlot(index);
        }
        var views = views();
        Objects.checkIndex(index, views.size());
        return views.get(index);
    }

    @Override
    public int size() {
        return storage instanceof SlottedStorage<V> slotted ? slotted.getSlotCount() : views().size();
    }

    @Override
    public R getResource(int index) {
        var view = view(index);
        // Остаток меньше единицы Mekanism сохраняется на стороне Fabric, но не занимает слот с нулевым количеством.
        return view.isResourceBlank() || view.getAmount() < converter.scale()
                ? converter.emptyResource() : converter.toResource(view.getResource());
    }

    @Override
    public long getAmountAsLong(int index) {
        var view = view(index);
        return view.isResourceBlank() ? 0 : view.getAmount() / converter.scale();
    }

    @Override
    public long getCapacityAsLong(int index, R resource) {
        return view(index).getCapacity() / converter.scale();
    }

    @Override
    public boolean isValid(int index, R resource) {
        return true;
    }

    /** Операция в каплях, округлённая вниз до целых единиц: если вышло не кратно — повтор на целое. */
    @FunctionalInterface
    private interface Operation {
        long apply(long droplets, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction);
    }

    private int whole(int amount, TransactionContext transaction, Operation operation) {
        long scale = converter.scale();
        long done;
        try (var tx = Transaction.open(transaction)) {
            done = operation.apply((long) amount * scale, tx);
            if (done % scale == 0) {
                tx.commit();
                return (int) (done / scale);
            }
        }
        long wholeUnits = done / scale;
        if (wholeUnits == 0) {
            return 0;
        }
        try (var tx = Transaction.open(transaction)) {
            done = operation.apply(wholeUnits * scale, tx);
            if (done == wholeUnits * scale) {
                tx.commit();
                return (int) wholeUnits;
            }
        }
        return 0;
    }

    @Override
    public int insert(int index, R resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) {
            return 0;
        }
        var variant = converter.toVariant(resource);
        if (storage instanceof SlottedStorage<V> slotted) {
            Objects.checkIndex(index, slotted.getSlotCount());
            SingleSlotStorage<V> slot = slotted.getSlot(index);
            return whole(amount, transaction, (droplets, tx) -> slot.insert(variant, droplets, tx));
        }
        return whole(amount, transaction, (droplets, tx) -> storage.insert(variant, droplets, tx));
    }

    @Override
    public int insert(R resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) {
            return 0;
        }
        var variant = converter.toVariant(resource);
        return whole(amount, transaction, (droplets, tx) -> storage.insert(variant, droplets, tx));
    }

    @Override
    public int extract(int index, R resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) {
            return 0;
        }
        var variant = converter.toVariant(resource);
        var view = view(index);
        return whole(amount, transaction, (droplets, tx) -> view.extract(variant, droplets, tx));
    }

    @Override
    public int extract(R resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) {
            return 0;
        }
        var variant = converter.toVariant(resource);
        return whole(amount, transaction, (droplets, tx) -> storage.extract(variant, droplets, tx));
    }

    @Override
    public String toString() {
        return "StorageHandler[" + storage + "]";
    }
}
