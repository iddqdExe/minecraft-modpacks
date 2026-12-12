package mekanism.port.fml.util.thread;

import mekanism.port.fml.LogicalSide;
import mekanism.port.fml.loading.FMLEnvironment;
import mekanism.port.neo.server.ServerLifecycleHooks;

public final class EffectiveSide {
    private EffectiveSide() {}
    public static LogicalSide get() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return FMLEnvironment.getDist().isDedicatedServer() || server != null && server.isSameThread()
                ? LogicalSide.SERVER : LogicalSide.CLIENT;
    }
}
