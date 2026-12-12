package rearth.oritech.port.neo.transfer;

import java.util.Objects;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.port.neo.transfer.access.ItemAccess;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.resource.Resource;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/**
 * Хранилище внутри предмета: содержимое лежит в компонентах предмета, изменения идут обменом предмета через ItemAccess.
 * Если доступ держит несколько одинаковых предметов, операция делится поровну на каждый.
 */
public abstract class ItemAccessResourceHandler<T extends Resource> implements ResourceHandler<T> {
    protected final ItemAccess itemAccess;
    protected final int size;

    protected ItemAccessResourceHandler(ItemAccess itemAccess, int size) {
        this.itemAccess = itemAccess;
        this.size = size;
    }

    protected abstract T getResourceFrom(ItemResource accessResource, int index);

    protected abstract int getAmountFrom(ItemResource accessResource, int index);

    /** Предмет с новым содержимым; null — предмет расходуется, пустой ресурс — изменение невозможно. */
    @Nullable
    protected abstract ItemResource update(ItemResource accessResource, int index, T newResource, int newAmount);

    @Override
    public boolean isValid(int index, T resource) {
        return true;
    }

    protected abstract int getCapacity(int index, T resource);

    @Override
    public int size() {
        return size;
    }

    @Override
    public T getResource(int index) {
        Objects.checkIndex(index, size);
        return getResourceFrom(itemAccess.getResource(), index);
    }

    @Override
    public long getAmountAsLong(int index) {
        Objects.checkIndex(index, size);
        return (long) itemAccess.getAmount() * getAmountFrom(itemAccess.getResource(), index);
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        Objects.checkIndex(index, size);
        return resource.isEmpty() || isValid(index, resource) ? (long) itemAccess.getAmount() * getCapacity(index, resource) : 0;
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int accessAmount = itemAccess.getAmount();
        if (accessAmount == 0) {
            return 0;
        }
        var accessResource = itemAccess.getResource();
        int currentPerItem = getAmountFrom(accessResource, index);
        if ((currentPerItem == 0 || resource.equals(getResourceFrom(accessResource, index))) && isValid(index, resource)) {
            int insertedPerItem = Math.min(amount / accessAmount, getCapacity(index, resource) - currentPerItem);
            if (insertedPerItem > 0) {
                return insertedPerItem * apply(update(accessResource, index, resource, currentPerItem + insertedPerItem), accessAmount, transaction);
            }
        }
        return 0;
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size);
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int accessAmount = itemAccess.getAmount();
        if (accessAmount == 0) {
            return 0;
        }
        var accessResource = itemAccess.getResource();
        if (resource.equals(getResourceFrom(accessResource, index))) {
            int currentPerItem = getAmountFrom(accessResource, index);
            int extractedPerItem = Math.min(amount / accessAmount, currentPerItem);
            if (extractedPerItem > 0) {
                return extractedPerItem * apply(update(accessResource, index, resource, currentPerItem - extractedPerItem), accessAmount, transaction);
            }
        }
        return 0;
    }

    private int apply(@Nullable ItemResource updated, int accessAmount, TransactionContext transaction) {
        if (updated == null) {
            return itemAccess.extract(itemAccess.getResource(), accessAmount, transaction);
        }
        if (updated.isEmpty()) {
            return 0;
        }
        return itemAccess.exchange(updated, accessAmount, transaction);
    }
}
