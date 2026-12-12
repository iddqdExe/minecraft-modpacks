package rearth.oritech.port.neo.transfer.transaction;

/**
 * Контекст транзакции в стиле NeoForge поверх транзакций Fabric: {@link #depth()} — вложенность транзакции Fabric.
 * Любой контекст Fabric можно передать в код Oritech через {@link #of}.
 */
public interface TransactionContext extends net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext {
    default int depth() {
        return nestingDepth();
    }

    static TransactionContext of(net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext fabric) {
        if (fabric instanceof TransactionContext context) {
            return context;
        }
        return new FabricView(fabric);
    }

    /** Контекст Fabric, увиденный как контекст NeoForge: все вызовы уходят в исходный контекст. */
    record FabricView(net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext delegate) implements TransactionContext {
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
    }
}
