package mekanism.port.neo.common;

import java.util.concurrent.ConcurrentHashMap;

public final class ItemAbility {
    private static final ConcurrentHashMap<String, ItemAbility> TYPES = new ConcurrentHashMap<>();
    private final String name;

    private ItemAbility(String name) { this.name = name; }
    public static ItemAbility get(String name) { return TYPES.computeIfAbsent(name, ItemAbility::new); }
    public String name() { return name; }
    @Override public String toString() { return name; }
}
