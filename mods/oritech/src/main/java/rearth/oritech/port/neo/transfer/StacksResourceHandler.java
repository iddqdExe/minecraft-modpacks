package rearth.oritech.port.neo.transfer;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Objects;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import rearth.oritech.port.neo.common.util.ValueIOSerializable;
import rearth.oritech.port.neo.transfer.resource.Resource;
import rearth.oritech.port.neo.transfer.transaction.SnapshotJournal;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/**
 * Хранилище на списке «стопок» (ItemStack, FluidStack). Каждый индекс — свой журнал снимков:
 * откат возвращает стопку, после коммита корневой транзакции вызывается {@link #onContentsChanged}.
 */
public abstract class StacksResourceHandler<S, T extends Resource> implements ResourceHandler<T>, ValueIOSerializable {
    public static final String VALUE_IO_KEY = "stacks";

    protected final S emptyStack;
    protected NonNullList<S> stacks;
    protected final Codec<NonNullList<S>> codec;
    private final ArrayList<IndexJournal> journals = new ArrayList<>();

    protected StacksResourceHandler(int size, S emptyStack, Codec<S> stackCodec) {
        this(NonNullList.withSize(size, emptyStack), emptyStack, stackCodec);
    }

    protected StacksResourceHandler(NonNullList<S> stacks, S emptyStack, Codec<S> stackCodec) {
        this.emptyStack = emptyStack;
        this.stacks = copyOf(stacks);
        this.codec = stackCodec.listOf().xmap(this::copyOf, list -> list);
        syncJournals();
    }

    @SuppressWarnings("unchecked")
    private NonNullList<S> copyOf(java.util.Collection<S> list) {
        return NonNullList.of(emptyStack, (S[]) list.toArray());
    }

    private void syncJournals() {
        while (journals.size() < stacks.size()) {
            journals.add(new IndexJournal(journals.size()));
        }
        while (journals.size() > stacks.size()) {
            journals.removeLast();
        }
    }

    protected void setStacks(NonNullList<S> stacks) {
        this.stacks = copyOf(stacks);
        syncJournals();
    }

    @Override
    public void serialize(ValueOutput output) {
        output.store(VALUE_IO_KEY, codec, stacks);
    }

    @Override
    public void deserialize(ValueInput input) {
        input.read(VALUE_IO_KEY, codec).ifPresent(list -> {
            stacks = list;
            syncJournals();
        });
    }

    /** Прямая запись без транзакции; уведомляет {@link #onContentsChanged}. */
    public void set(int index, T resource, int amount) {
        TransferPreconditions.checkNonNegative(amount);
        if (resource.isEmpty() && amount > 0) {
            throw new IllegalArgumentException("Resource is empty but the amount is positive: " + amount);
        }
        S previous = stacks.set(index, getStackFrom(resource, amount));
        onContentsChanged(index, previous);
    }

    protected abstract T getResourceFrom(S stack);

    protected abstract int getAmountFrom(S stack);

    protected abstract S getStackFrom(T resource, int amount);

    protected abstract S copyOf(S stack);

    protected boolean matches(S stack, T resource) {
        return getResourceFrom(stack).equals(resource);
    }

    @Override
    public boolean isValid(int index, T resource) {
        return true;
    }

    protected abstract int getCapacity(int index, T resource);

    /** После коммита корневой транзакции или после {@link #set}. */
    protected void onContentsChanged(int index, S previousContents) {
    }

    public NonNullList<S> copyToList() {
        return copyOf(stacks);
    }

    @Override
    public int size() {
        return stacks.size();
    }

    @Override
    public T getResource(int index) {
        Objects.checkIndex(index, size());
        return getResourceFrom(stacks.get(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        Objects.checkIndex(index, size());
        return getAmountFrom(stacks.get(index));
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        Objects.checkIndex(index, size());
        return resource.isEmpty() || isValid(index, resource) ? getCapacity(index, resource) : 0;
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size());
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        S current = stacks.get(index);
        int currentAmount = getAmountFrom(current);
        if ((currentAmount == 0 || matches(current, resource)) && isValid(index, resource)) {
            int inserted = Math.min(amount, getCapacity(index, resource) - currentAmount);
            if (inserted > 0) {
                journals.get(index).updateSnapshots(transaction);
                stacks.set(index, getStackFrom(resource, currentAmount + inserted));
                return inserted;
            }
        }
        return 0;
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        Objects.checkIndex(index, size());
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        S current = stacks.get(index);
        if (matches(current, resource)) {
            int currentAmount = getAmountFrom(current);
            int extracted = Math.min(amount, currentAmount);
            if (extracted > 0) {
                journals.get(index).updateSnapshots(transaction);
                stacks.set(index, getStackFrom(resource, currentAmount - extracted));
                return extracted;
            }
        }
        return 0;
    }

    private final class IndexJournal extends SnapshotJournal<S> {
        private final int index;

        private IndexJournal(int index) {
            this.index = index;
        }

        @Override
        protected S createSnapshot() {
            return copyOf(stacks.get(index));
        }

        @Override
        protected void revertToSnapshot(S snapshot) {
            stacks.set(index, snapshot);
        }

        @Override
        protected void onRootCommit(S originalState) {
            onContentsChanged(index, originalState);
        }
    }
}
