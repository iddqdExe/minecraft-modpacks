package mekanism.port.neo.transfer.transaction;

import java.util.Objects;

/** Откладывает побочный эффект до успешного подтверждения внешней транзакции. */
public final class RootCommitJournal extends SnapshotJournal<Boolean> {
    private final Runnable action;

    public RootCommitJournal(Runnable action) {
        this.action = Objects.requireNonNull(action);
    }

    @Override protected Boolean createSnapshot() { return Boolean.TRUE; }
    @Override protected void revertToSnapshot(Boolean ignored) {}
    @Override protected void onRootCommit(Boolean ignored) { action.run(); }
}
