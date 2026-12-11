package owmii.powah.lib.logistics.inventory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Слоты предметов Powah. Вместо ItemStacksResourceHandler NeoForge — SlottedStorage Fabric:
 * его можно отдать в ItemStorage.SIDED как есть. Индексные методы оставлены для кода Powah.
 */
public class ItemStackHandler implements SlottedStorage<ItemVariant> {
    protected final NonNullList<ItemStack> stacks;
    private final List<Slot> slots;

    public ItemStackHandler(int size) {
        this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
        this.slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            slots.add(new Slot(i));
        }
    }

    public int size() {
        return stacks.size();
    }

    public ItemStack getStackInSlot(int slot) {
        return stacks.get(slot);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        var previous = this.stacks.set(slot, stack);
        onContentsChanged(slot, previous);
    }

    public ItemVariant getResource(int index) {
        return ItemVariant.of(stacks.get(index));
    }

    public int getAmountAsInt(int index) {
        return stacks.get(index).getCount();
    }

    /** Можно ли положить предмет в слот. Переопределяют машины. */
    public boolean isValid(int slot, ItemVariant resource) {
        return true;
    }

    /** Можно ли забрать предмет из слота снаружи и логикой машины. */
    public boolean canExtract(int slot, ItemVariant resource) {
        return true;
    }

    protected int getSlotLimit(int slot) {
        return 64;
    }

    /** Сколько предметов поместится в слот; для пустого ресурса — лимит слота. */
    protected int getCapacity(int index, ItemVariant resource) {
        if (resource.isBlank()) {
            return getSlotLimit(index);
        }
        int maxStack = resource.getComponents().getOrDefault(DataComponents.MAX_STACK_SIZE, 64);
        return Math.min(getSlotLimit(index), maxStack);
    }

    public int getCapacityAsInt(int index, ItemVariant resource) {
        return getCapacity(index, resource);
    }

    /** Вызывается после применения изменений слота (по итоговому коммиту транзакции или прямой записи). */
    protected void onContentsChanged(int index, ItemStack previousContents) {
    }

    public long insert(int index, ItemVariant resource, long maxAmount, TransactionContext tx) {
        return slots.get(index).insert(resource, maxAmount, tx);
    }

    public long extract(int index, ItemVariant resource, long maxAmount, TransactionContext tx) {
        return slots.get(index).extract(resource, maxAmount, tx);
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        return StorageUtil.insertStacking(slots, resource, maxAmount, tx);
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        long extracted = 0;
        for (var slot : slots) {
            extracted += slot.extract(resource, maxAmount - extracted, tx);
            if (extracted == maxAmount) {
                break;
            }
        }
        return extracted;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Iterator<StorageView<ItemVariant>> iterator() {
        return (Iterator) slots.iterator();
    }

    @Override
    public int getSlotCount() {
        return slots.size();
    }

    @Override
    public SingleSlotStorage<ItemVariant> getSlot(int slot) {
        return slots.get(slot);
    }

    public void serialize(ValueOutput output) {
        ContainerHelper.saveAllItems(output, stacks);
    }

    public void deserialize(ValueInput input) {
        for (int i = 0; i < stacks.size(); i++) {
            stacks.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(input, stacks);
    }

    protected void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= stacks.size())
            throw new RuntimeException("Slot " + slot + " not in valid range - [0," + stacks.size() + ")");
    }

    private final class Slot extends SingleStackStorage {
        private final int index;

        private Slot(int index) {
            this.index = index;
        }

        @Override
        protected ItemStack getStack() {
            return stacks.get(index);
        }

        @Override
        protected void setStack(ItemStack stack) {
            stacks.set(index, stack);
        }

        @Override
        protected boolean canInsert(ItemVariant itemVariant) {
            return isValid(index, itemVariant);
        }

        @Override
        protected boolean canExtract(ItemVariant itemVariant) {
            return ItemStackHandler.this.canExtract(index, itemVariant);
        }

        @Override
        protected int getCapacity(ItemVariant itemVariant) {
            return ItemStackHandler.this.getCapacity(index, itemVariant);
        }

        @Override
        protected void onFinalCommit() {
            onContentsChanged(index, ItemStack.EMPTY);
        }
    }
}
