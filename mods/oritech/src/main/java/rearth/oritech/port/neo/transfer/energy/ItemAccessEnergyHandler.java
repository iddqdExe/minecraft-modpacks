package rearth.oritech.port.neo.transfer.energy;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import rearth.oritech.port.neo.transfer.TransferPreconditions;
import rearth.oritech.port.neo.transfer.access.ItemAccess;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/** Энергия в предмете: число в компоненте; изменение — обмен предмета через ItemAccess. */
public class ItemAccessEnergyHandler implements EnergyHandler {
    protected final ItemAccess itemAccess;
    protected final Item validItem;
    protected final DataComponentType<Integer> energyComponent;
    protected final int capacity;
    protected final int maxInsert;
    protected final int maxExtract;

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity) {
        this(itemAccess, energyComponent, capacity, capacity);
    }

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity, int maxTransfer) {
        this(itemAccess, energyComponent, capacity, maxTransfer, maxTransfer);
    }

    public ItemAccessEnergyHandler(ItemAccess itemAccess, DataComponentType<Integer> energyComponent, int capacity, int maxInsert, int maxExtract) {
        TransferPreconditions.checkNonNegative(capacity);
        TransferPreconditions.checkNonNegative(maxInsert);
        TransferPreconditions.checkNonNegative(maxExtract);
        this.itemAccess = itemAccess;
        this.validItem = itemAccess.getResource().getItem();
        this.energyComponent = energyComponent;
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
    }

    protected int getAmountFrom(ItemResource accessResource) {
        return accessResource.is(validItem) ? accessResource.getOrDefault(energyComponent, 0) : 0;
    }

    protected ItemResource update(ItemResource accessResource, int newAmount) {
        return accessResource.with(energyComponent, newAmount);
    }

    @Override
    public long getAmountAsLong() {
        return (long) itemAccess.getAmount() * getAmountFrom(itemAccess.getResource());
    }

    @Override
    public long getCapacityAsLong() {
        return itemAccess.getResource().is(validItem) ? (long) itemAccess.getAmount() * capacity : 0;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int accessAmount = itemAccess.getAmount();
        if (accessAmount == 0) {
            return 0;
        }
        int perItem = Math.min(maxInsert, amount / accessAmount);
        var accessResource = itemAccess.getResource();
        if (perItem == 0 || !accessResource.is(validItem)) {
            return 0;
        }
        int current = getAmountFrom(accessResource);
        int inserted = Math.min(perItem, capacity - current);
        if (inserted <= 0) {
            return 0;
        }
        var filled = update(accessResource, current + inserted);
        return filled.isEmpty() ? 0 : inserted * itemAccess.exchange(filled, accessAmount, transaction);
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        int accessAmount = itemAccess.getAmount();
        if (accessAmount == 0) {
            return 0;
        }
        int perItem = Math.min(maxExtract, amount / accessAmount);
        if (perItem == 0) {
            return 0;
        }
        var accessResource = itemAccess.getResource();
        int current = getAmountFrom(accessResource);
        int extracted = Math.min(perItem, current);
        if (extracted <= 0) {
            return 0;
        }
        var emptied = update(accessResource, current - extracted);
        return emptied.isEmpty() ? 0 : extracted * itemAccess.exchange(emptied, accessAmount, transaction);
    }
}
