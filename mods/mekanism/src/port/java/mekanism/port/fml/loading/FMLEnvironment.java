package mekanism.port.fml.loading;

import mekanism.port.api.distmarker.Dist;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

public final class FMLEnvironment {
    private FMLEnvironment() {}
    public static Dist getDist() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? Dist.CLIENT : Dist.DEDICATED_SERVER;
    }
    public static boolean isProduction() { return !FabricLoader.getInstance().isDevelopmentEnvironment(); }
}
