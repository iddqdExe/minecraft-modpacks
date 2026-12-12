package rearth.oritech.port.neo.registries;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.port.neo.fluids.FluidType;

/**
 * Реестры NeoForge, которых нет в Minecraft. Типы жидкостей живут в отдельном реестре порта:
 * в корневой реестр он не добавляется и по сети не синхронизируется (типы одинаковы на клиенте и сервере).
 */
public final class NeoForgeRegistries {
    private NeoForgeRegistries() {
    }

    public static final class Keys {
        public static final ResourceKey<Registry<FluidType>> FLUID_TYPES = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("oritech", "port_fluid_type"));

        private Keys() {
        }
    }

    public static final Registry<FluidType> FLUID_TYPES = new MappedRegistry<>(Keys.FLUID_TYPES, Lifecycle.stable());

    @Nullable
    @SuppressWarnings("unchecked")
    static <R> Registry<R> byKey(ResourceKey<? extends Registry<R>> key) {
        if (key.equals(Keys.FLUID_TYPES)) {
            return (Registry<R>) FLUID_TYPES;
        }
        return null;
    }
}
