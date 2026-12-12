package mekanism.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Один набор слотов для меню, воронок и Fabric Transfer. Изменения Transfer видны миру после commit. */
abstract class MachineInventory extends BlockEntity implements WorldlyContainer {
    protected final NonNullList<ItemStack> inventory;
    private final List<Journal> journals = new ArrayList<>();

    protected MachineInventory(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        inventory = NonNullList.withSize(slots, ItemStack.EMPTY);
        for (int i = 0; i < slots; i++) journals.add(new Journal(i));
    }

    @Override public int getContainerSize() { return inventory.size(); }
    @Override public boolean isEmpty() { return inventory.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int index) { return inventory.get(index); }
    @Override public ItemStack removeItemNoUpdate(int index) { return ContainerHelper.takeItem(inventory, index); }
    @Override public boolean stillValid(Player player) { return !isRemoved() && Container.stillValidBlockEntity(this, player); }

    @Override
    public void setItem(int index, ItemStack stack) {
        inventory.set(index, stack);
        setChanged();
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        var taken = ContainerHelper.removeItem(inventory, index, amount);
        if (!taken.isEmpty()) setChanged();
        return taken;
    }

    @Override public void clearContent() {
        inventory.clear();
        setChanged();
    }

    // Один журнал на слот, даже когда в одной транзакции используются две стороны одной машины.
    private final class Journal extends SnapshotParticipant<ItemStack> {
        final int slot;
        Journal(int slot) { this.slot = slot; }
        @Override protected ItemStack createSnapshot() { return getItem(slot).copy(); }
        @Override protected void readSnapshot(ItemStack snapshot) { inventory.set(slot, snapshot); }
        @Override protected void onFinalCommit() { setChanged(); }
    }

    private SingleSlotStorage<ItemVariant> slot(int index, Predicate<ItemStack> accepts, Predicate<ItemStack> releases) {
        return new SingleSlotStorage<>() {
            @Override public ItemVariant getResource() { return ItemVariant.of(getItem(index)); }
            @Override public boolean isResourceBlank() { return getItem(index).isEmpty(); }
            @Override public long getAmount() { return getItem(index).getCount(); }
            @Override public long getCapacity() {
                return isResourceBlank() ? getMaxStackSize() : getMaxStackSize(getItem(index));
            }
            @Override public long insert(ItemVariant resource, long max, TransactionContext tx) {
                StoragePreconditions.notBlankNotNegative(resource, max);
                ItemStack before = getItem(index);
                ItemStack stack = resource.toStack();
                if (isRemoved() || (!before.isEmpty() && !resource.matches(before)) || !accepts.test(stack)) return 0;
                int count = (int) Math.min(max, Math.max(0, getMaxStackSize(stack) - before.getCount()));
                if (count > 0) {
                    journals.get(index).updateSnapshots(tx);
                    inventory.set(index, resource.toStack(before.getCount() + count));
                }
                return count;
            }

            @Override public long extract(ItemVariant resource, long max, TransactionContext tx) {
                StoragePreconditions.notBlankNotNegative(resource, max);
                ItemStack before = getItem(index);
                if (isRemoved() || !resource.matches(before) || !releases.test(before)) return 0;
                int count = (int) Math.min(max, before.getCount());
                if (count > 0) {
                    journals.get(index).updateSnapshots(tx);
                    inventory.set(index, before.copyWithCount(before.getCount() - count));
                }
                return count;
            }
        };
    }

    /** Обмен содержимым аккумулятора/ёмкости должен вернуть изменённый предмет в тот же слот. */
    protected ContainerItemContext internalContext(int index) {
        return ContainerItemContext.ofSingleSlot(slot(index, stack -> true, stack -> true));
    }

    public Storage<ItemVariant> items(Direction side) {
        // Не возвращаем null для закрытой стороны: Fabric применил бы запасной провайдер Container.
        var parts = new ArrayList<Storage<ItemVariant>>();
        for (int index : getSlotsForFace(side)) {
            parts.add(slot(index, stack -> canPlaceItemThroughFace(index, stack, side),
                    stack -> canTakeItemThroughFace(index, stack, side)));
        }
        return new CombinedStorage<>(parts);
    }
}
