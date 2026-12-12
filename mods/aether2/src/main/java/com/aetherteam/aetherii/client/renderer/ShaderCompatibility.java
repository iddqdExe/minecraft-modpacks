package com.aetherteam.aetherii.client.renderer;

import com.aetherteam.aetherii.AetherII;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.BooleanSupplier;

public final class ShaderCompatibility {
    private static final BooleanSupplier INACTIVE = () -> false;
    private static volatile BooleanSupplier active = findAetherium();

    private ShaderCompatibility() {}

    // Только при активном пакете используем стандартный полупрозрачный пайплайн для сущностей.
    // Держим ссылку на метод, а не на состояние пакета — игрок может сменить его в меню.
    private static BooleanSupplier findAetherium() {
        if (!FabricLoader.getInstance().isModLoaded("aetherium")) return INACTIVE;
        try {
            Class<?> engine = Class.forName("dev.spacebod.aetherium.shaders.engine.ShaderPackEngine");
            var lookup = MethodHandles.publicLookup();
            MethodHandle packActive = lookup.findVirtual(engine, "packActive", MethodType.methodType(boolean.class));
            MethodHandle probe = MethodHandles.filterReturnValue(
                    lookup.findStatic(engine, "get", MethodType.methodType(engine)), packActive);
            return () -> {
                try {
                    return (boolean) probe.invokeExact();
                } catch (Throwable failure) {
                    if (failure instanceof Error error && !(failure instanceof LinkageError)) throw error;
                    active = INACTIVE;
                    AetherII.LOGGER.warn("Не удалось определить состояние шейдера Aetherium", failure);
                    return false;
                }
            };
        } catch (ReflectiveOperationException | LinkageError failure) {
            AetherII.LOGGER.warn("Не найден интерфейс Aetherium 0.1.4", failure);
            return INACTIVE;
        }
    }

    public static boolean areShadersActive() {
        return active.getAsBoolean();
    }
}
