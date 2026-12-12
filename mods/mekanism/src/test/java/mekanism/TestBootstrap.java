package mekanism;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;

/** Однократная инициализация ванильных компонентов предметов в JVM тестов без сервера. */
public final class TestBootstrap {
    private static boolean initialized;

    private TestBootstrap() {}

    public static synchronized void init() {
        if (initialized) return;
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var provider = VanillaRegistries.createWorldLookup();
        for (DataComponentInitializers.PendingComponents<?> init : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(provider)) {
            init.apply();
        }
        initialized = true;
    }
}
