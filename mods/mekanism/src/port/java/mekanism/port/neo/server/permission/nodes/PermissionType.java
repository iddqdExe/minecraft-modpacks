package mekanism.port.neo.server.permission.nodes;

import net.fabricmc.fabric.api.permission.v1.PermissionNode;

@FunctionalInterface
public interface PermissionType<T> {
    PermissionNode<T> create(String namespace, String name);
}
