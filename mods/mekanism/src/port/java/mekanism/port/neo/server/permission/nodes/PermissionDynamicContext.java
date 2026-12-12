package mekanism.port.neo.server.permission.nodes;

public record PermissionDynamicContext<T>(PermissionDynamicContextKey<T> key, T value) {}
