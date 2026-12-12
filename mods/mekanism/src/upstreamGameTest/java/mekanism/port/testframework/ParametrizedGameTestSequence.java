package mekanism.port.testframework;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTestSequence;

/** Каждый шаг ставится в ванильную очередь. Значение thenMap вычисляется в его тик, а не при регистрации. */
public final class ParametrizedGameTestSequence<T> {
    private final GameTestSequence sequence;
    private T value;

    ParametrizedGameTestSequence(GameTestSequence sequence) {
        this.sequence = sequence;
    }

    public <R> ParametrizedGameTestSequence<R> thenMap(Supplier<R> map) {
        var child = new ParametrizedGameTestSequence<R>(sequence);
        sequence.thenExecute(() -> child.value = map.get());
        return child;
    }

    public ParametrizedGameTestSequence<T> thenSequence(Consumer<ParametrizedGameTestSequence<Void>> build) {
        build.accept(new ParametrizedGameTestSequence<>(sequence));
        return this;
    }

    public ParametrizedGameTestSequence<T> thenExecute(Consumer<T> action) {
        return thenExecute(() -> action.accept(value));
    }

    public ParametrizedGameTestSequence<T> thenExecute(Runnable action) {
        sequence.thenExecute(action);
        return this;
    }

    public ParametrizedGameTestSequence<T> thenWaitUntil(Runnable condition) {
        sequence.thenWaitUntil(condition);
        return this;
    }

    public ParametrizedGameTestSequence<T> thenIdle(int ticks) {
        sequence.thenIdle(ticks);
        return this;
    }

    public ParametrizedGameTestSequence<T> thenExecuteAfter(int ticks, Consumer<T> action) {
        return thenExecuteAfter(ticks, () -> action.accept(value));
    }

    public ParametrizedGameTestSequence<T> thenExecuteAfter(int ticks, Runnable action) {
        sequence.thenExecuteAfter(ticks, action);
        return this;
    }

    public void thenSucceed() { sequence.thenSucceed(); }
}
