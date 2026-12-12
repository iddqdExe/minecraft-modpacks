package mekanism.port.neo.transfer.transaction;

import java.util.ArrayList;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.Result;

/**
 * Журнал снимков в стиле NeoForge поверх транзакций Fabric. Перед первым изменением на каждом уровне вложенности
 * вызывается {@link #updateSnapshots}; откат восстанавливает снимок, коммит вложенной транзакции передаёт снимок
 * родителю, а после коммита корневой вызывается {@link #onRootCommit} с состоянием до всей транзакции.
 */
public abstract class SnapshotJournal<T> implements net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.CloseCallback,
        net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext.OuterCloseCallback {
    private static final Object NO_SNAPSHOT = new Object();

    private final ArrayList<Object> snapshots = new ArrayList<>();
    private int snapshotCount = 0;
    private Object originalState = NO_SNAPSHOT;

    protected abstract T createSnapshot();

    protected abstract void revertToSnapshot(T snapshot);

    protected void releaseSnapshot(T snapshot) {
    }

    /** После коммита корневой транзакции, если журнал в ней участвовал. */
    protected void onRootCommit(T originalState) {
    }

    public final boolean isInTransaction() {
        return snapshotCount > 0;
    }

    public void updateSnapshots(TransactionContext transaction) {
        updateSnapshots((net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext) transaction);
    }

    public void updateSnapshots(net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
        int depth = transaction.nestingDepth();
        while (snapshots.size() <= depth) {
            snapshots.add(NO_SNAPSHOT);
        }
        if (snapshots.get(depth) == NO_SNAPSHOT) {
            snapshots.set(depth, createSnapshot());
            snapshotCount++;
            transaction.addCloseCallback(this);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public final void onClose(net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction, Result result) {
        int depth = transaction.nestingDepth();
        T snapshot = (T) snapshots.set(depth, NO_SNAPSHOT);
        if (result.wasAborted()) {
            revertToSnapshot(snapshot);
            releaseSnapshot(snapshot);
            snapshotCount--;
        } else if (depth == 0) {
            // Внешний коммит: Fabric не даёт открыть новую внешнюю транзакцию до конца обратных вызовов,
            // поэтому на этот момент журнал не ждёт другого onRootCommit
            originalState = snapshot;
            transaction.addOuterCloseCallback(this);
            snapshotCount = 0;
        } else if (snapshots.get(depth - 1) == NO_SNAPSHOT) {
            // Родитель ещё не помнит состояние: этот снимок и есть состояние до родителя
            snapshots.set(depth - 1, snapshot);
            transaction.getOpenTransaction(depth - 1).addCloseCallback(this);
        } else {
            releaseSnapshot(snapshot);
            snapshotCount--;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public final void afterOuterClose(Result result) {
        T original = (T) originalState;
        originalState = NO_SNAPSHOT;
        onRootCommit(original);
        releaseSnapshot(original);
    }
}
