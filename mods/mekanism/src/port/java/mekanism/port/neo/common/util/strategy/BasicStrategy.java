package mekanism.port.neo.common.util.strategy;

import it.unimi.dsi.fastutil.Hash;
import java.util.Objects;

/** Сравнение ключей кэша рецептов по содержимому компонентов. */
public enum BasicStrategy implements Hash.Strategy<Object> {
    BASIC;

    @Override
    public int hashCode(Object value) {
        return Objects.hashCode(value);
    }

    @Override
    public boolean equals(Object left, Object right) {
        return Objects.equals(left, right);
    }
}
