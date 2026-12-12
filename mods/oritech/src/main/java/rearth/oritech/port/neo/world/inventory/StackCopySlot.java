package rearth.oritech.port.neo.world.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Слот, который показывает копию содержимого и пишет изменения обратно, как StackCopySlot NeoForge.
 * Меню и код ванили меняют выданную стопку на месте — {@link #setChanged()} переносит это в хранилище.
 */
public abstract class StackCopySlot extends Slot {
    private static final Container EMPTY = new SimpleContainer(0);
    @Nullable
    private ItemStack cachedReturnedStack = null;

    public StackCopySlot(int slot, int x, int y) {
        super(EMPTY, slot, x, y);
    }

    protected abstract ItemStack getStackCopy();

    protected abstract void setStackCopy(ItemStack stack);

    @Override
    public final ItemStack getItem() {
        return cachedReturnedStack = getStackCopy();
    }

    @Override
    public final void set(ItemStack stack) {
        setStackCopy(stack);
        cachedReturnedStack = stack;
    }

    @Override
    public final void setChanged() {
        if (cachedReturnedStack != null && !ItemStack.matches(cachedReturnedStack, getStackCopy())) {
            set(cachedReturnedStack);
        }
    }

    @Override
    public ItemStack remove(int amount) {
        var stack = getStackCopy().copy();
        var removed = stack.split(amount);
        set(stack);
        clearCachedReturnStack();
        return removed;
    }

    protected void clearCachedReturnStack() {
        cachedReturnedStack = null;
    }
}
