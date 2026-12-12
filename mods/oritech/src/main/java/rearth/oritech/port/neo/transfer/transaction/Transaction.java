package rearth.oritech.port.neo.transfer.transaction;

import org.jetbrains.annotations.Nullable;

/**
 * Транзакция в стиле NeoForge: обёртка над транзакцией Fabric. Закрытие без {@link #commit()} откатывает изменения,
 * как и в NeoForge. Обёртка сама является контекстом Fabric, поэтому её можно отдавать хранилищам других модов.
 */
public final class Transaction implements TransactionContext, AutoCloseable {
    private final net.fabricmc.fabric.api.transfer.v1.transaction.Transaction delegate;

    private Transaction(net.fabricmc.fabric.api.transfer.v1.transaction.Transaction delegate) {
        this.delegate = delegate;
    }

    /** Новая корневая транзакция; падает, если транзакция уже открыта (как openOuter в Fabric). */
    public static Transaction openRoot() {
        return new Transaction(net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter());
    }

    /** Вложенная транзакция в {@code parent} или корневая, если родителя нет. */
    public static Transaction open(@Nullable net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext parent) {
        return new Transaction(net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openNested(parent));
    }

    /** Текущая открытая транзакция или null. */
    @Nullable
    public static TransactionContext getCurrentOpenedTransaction() {
        var current = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.getCurrentUnsafe();
        return current == null ? null : TransactionContext.of(current);
    }

    public void commit() {
        delegate.commit();
    }

    public void abort() {
        delegate.abort();
    }

    @Override
    public void close() {
        delegate.close();
    }

    public net.fabricmc.fabric.api.transfer.v1.transaction.Transaction fabric() {
        return delegate;
    }

    @Override
    public net.fabricmc.fabric.api.transfer.v1.transaction.Transaction openNested() {
        return delegate.openNested();
    }

    @Override
    public int nestingDepth() {
        return delegate.nestingDepth();
    }

    @Override
    public net.fabricmc.fabric.api.transfer.v1.transaction.Transaction getOpenTransaction(int nestingDepth) {
        return delegate.getOpenTransaction(nestingDepth);
    }

    @Override
    public void addCloseCallback(CloseCallback closeCallback) {
        delegate.addCloseCallback(closeCallback);
    }

    @Override
    public void addOuterCloseCallback(OuterCloseCallback outerCloseCallback) {
        delegate.addOuterCloseCallback(outerCloseCallback);
    }

    @Override
    public String toString() {
        return "Transaction[depth=" + depth() + "]";
    }
}
