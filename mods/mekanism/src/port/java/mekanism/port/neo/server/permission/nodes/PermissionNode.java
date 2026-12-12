package mekanism.port.neo.server.permission.nodes;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

public final class PermissionNode<T> {
    private final String fullName;
    private final PermissionType<T> type;
    private final PermissionResolver<T> resolver;
    private final net.fabricmc.fabric.api.permission.v1.PermissionNode<T> node;
    private final List<PermissionDynamicContextKey<?>> keys;

    public PermissionNode(String namespace, String name, PermissionType<T> type, PermissionResolver<T> resolver,
          PermissionDynamicContextKey<?>... keys) {
        fullName = namespace + "." + name;
        this.type = type;
        this.resolver = resolver;
        this.keys = List.of(keys);
        node = type.create(namespace, name);
    }

    public String getNodeName() { return fullName; }
    public PermissionType<T> getType() { return type; }
    public PermissionResolver<T> getDefaultResolver() { return resolver; }
    public List<PermissionDynamicContextKey<?>> getDynamicContextKeys() { return keys; }
    public net.fabricmc.fabric.api.permission.v1.PermissionNode<T> fabric() { return node; }

    @FunctionalInterface
    public interface PermissionResolver<T> {
        T resolve(@Nullable ServerPlayer player, UUID id, PermissionDynamicContext<?>... context);
    }
}
