package mekanism.port.neo.server.permission.nodes;

public record PermissionDynamicContextKey<T>(String name, Class<T> type) {}
