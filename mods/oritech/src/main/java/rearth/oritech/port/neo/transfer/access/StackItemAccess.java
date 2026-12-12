package rearth.oritech.port.neo.transfer.access;

import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import rearth.oritech.port.neo.transfer.TransferPreconditions;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.SnapshotJournal;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/**
 * Доступ к отдельной стопке. Во время транзакции работаем с копией; после коммита корневой транзакции
 * количество и компоненты переносятся в исходный объект ItemStack, чтобы его видели все, кто его держит
 * (инвентарь сущности, слот), как в NeoForge.
 */
final class StackItemAccess implements ItemAccess {
    private final ItemStack original;
    private final Item item;
    /** Текущее содержимое; объект не меняем, только заменяем — снимки держат ссылки. */
    private ItemStack current;
    private final Journal journal = new Journal();

    StackItemAccess(ItemStack stack) {
        this.original = stack;
        this.item = stack.getItem();
        this.current = stack;
    }

    private ItemStack current() {
        return journal.isInTransaction() ? current : original;
    }

    @Override
    public ItemResource getResource() {
        return ItemResource.of(current());
    }

    @Override
    public int getAmount() {
        return current().getCount();
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (!resource.is(item)) {
            return 0;
        }
        var stack = current();
        if (!stack.isEmpty() && !resource.matches(stack)) {
            return 0;
        }
        int count = stack.getCount();
        int inserted = Math.min(amount, resource.getMaxStackSize() - count);
        if (inserted <= 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        current = resource.toStack(count + inserted);
        return inserted;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        var stack = current();
        if (stack.isEmpty() || !resource.matches(stack)) {
            return 0;
        }
        int extracted = Math.min(amount, stack.getCount());
        if (extracted <= 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        current = stack.copyWithCount(stack.getCount() - extracted);
        return extracted;
    }

    private final class Journal extends SnapshotJournal<ItemStack> {
        @Override
        protected ItemStack createSnapshot() {
            return isInTransaction() ? current : original;
        }

        @Override
        protected void revertToSnapshot(ItemStack snapshot) {
            current = snapshot;
        }

        @Override
        protected void onRootCommit(ItemStack originalState) {
            var result = current;
            current = original;
            if (result == original) {
                return;
            }
            if (result.isEmpty()) {
                original.setCount(0);
                return;
            }
            original.setCount(result.getCount());
            ((PatchedDataComponentMap) original.getComponents()).restorePatch(result.getComponentsPatch());
        }
    }
}
