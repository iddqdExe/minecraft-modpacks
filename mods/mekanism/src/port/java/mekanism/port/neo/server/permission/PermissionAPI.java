package mekanism.port.neo.server.permission;

import java.util.UUID;
import mekanism.port.neo.server.permission.nodes.PermissionDynamicContext;
import mekanism.port.neo.server.permission.nodes.PermissionNode;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

public final class PermissionAPI {
    private PermissionAPI() {}

    public static <T> T getPermission(ServerPlayer player, PermissionNode<T> node, PermissionDynamicContext<?>... context) {
        T decision = player.checkPermission(node.fabric());
        return decision != null ? decision : node.getDefaultResolver().resolve(player, player.getUUID(), context);
    }

    public static <T> T getOfflinePermission(UUID id, PermissionNode<T> node, PermissionDynamicContext<?>... context) {
        // Синхронный API Mekanism не может ждать загрузку профиля Fabric в серверном потоке.
        // Передаём UUID и минимальный уровень доступа, даже если этот игрок был оператором.
        var offline = PermissionContext.create(id, PermissionContext.Type.PLAYER, PermissionLevel.ALL);
        T decision = offline.checkPermission(node.fabric());
        return decision != null ? decision : node.getDefaultResolver().resolve(null, id, context);
    }
}
