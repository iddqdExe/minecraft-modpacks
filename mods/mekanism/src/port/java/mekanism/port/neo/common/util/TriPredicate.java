package mekanism.port.neo.common.util;

@FunctionalInterface
public interface TriPredicate<A, B, C> {
    boolean test(A first, B second, C third);
}
