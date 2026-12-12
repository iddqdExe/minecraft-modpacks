package mekanism.port.neo.server.permission.events;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.port.bus.api.Event;
import mekanism.port.neo.server.permission.nodes.PermissionNode;

public abstract class PermissionGatherEvent extends Event {
    public static final class Nodes extends PermissionGatherEvent {
        private final Map<String, PermissionNode<?>> nodes = new LinkedHashMap<>();

        public void addNodes(Collection<PermissionNode<?>> permissions) {
            for (var permission : permissions) {
                var name = permission.getNodeName();
                if (nodes.putIfAbsent(name, permission) != null) {
                    throw new IllegalStateException("Двойная регистрация права " + name);
                }
            }
        }

        public List<PermissionNode<?>> getNodes() { return List.copyOf(nodes.values()); }
    }
}
