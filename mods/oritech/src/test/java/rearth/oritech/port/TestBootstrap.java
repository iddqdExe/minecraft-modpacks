package rearth.oritech.port;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;

/**
 * Загрузка реестров Minecraft для юнит-тестов: как в тестах Fabric Transfer API 26.3
 * (без привязки компонентов предметов ItemStack не работает).
 */
public final class TestBootstrap {
    private static boolean done;

    private TestBootstrap() {
    }

    public static synchronized void init() {
        if (done) {
            return;
        }
        // GeckoLib ищет свою реализацию через ServiceLoader по загрузчику потока; в тестах это должен быть Knot.
        Thread.currentThread().setContextClassLoader(TestBootstrap.class.getClassLoader());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(DataComponentInitializers.PendingComponents::apply);
        done = true;
    }
}
