package mekanism.port.neo.registries;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;
import mekanism.port.neo.fluids.FluidType;
import mekanism.port.neo.attachment.AttachmentType;

/**
 * Реестры NeoForge, которых нет в Minecraft. Типы жидкостей живут в отдельном реестре порта:
 * в корневой реестр он не добавляется и по сети не синхронизируется (типы одинаковы на клиенте и сервере).
 */
public final class NeoForgeRegistries {
    private NeoForgeRegistries() {
    }

    public static final class Keys {
        public static final ResourceKey<Registry<FluidType>> FLUID_TYPES = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("mekanism", "port_fluid_type"));
        public static final ResourceKey<Registry<AttachmentType<?>>> ATTACHMENT_TYPES = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("mekanism", "port_attachment_type"));
        public static final ResourceKey<Registry<EntityDataSerializer<?>>> ENTITY_DATA_SERIALIZERS = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("mekanism", "port_entity_data_serializer"));

        private Keys() {
        }
    }

    public static final Registry<FluidType> FLUID_TYPES = new MappedRegistry<>(Keys.FLUID_TYPES, Lifecycle.stable());
    public static final Registry<AttachmentType<?>> ATTACHMENT_TYPES = new MappedRegistry<>(Keys.ATTACHMENT_TYPES, Lifecycle.stable());
    public static final Registry<EntityDataSerializer<?>> ENTITY_DATA_SERIALIZERS = new MappedRegistry<>(Keys.ENTITY_DATA_SERIALIZERS, Lifecycle.stable());

    @Nullable
    @SuppressWarnings("unchecked")
    static <R> Registry<R> byKey(ResourceKey<? extends Registry<R>> key) {
        if (key.equals(Keys.FLUID_TYPES)) {
            return (Registry<R>) FLUID_TYPES;
        }
        if (key.equals(Keys.ATTACHMENT_TYPES)) return (Registry<R>) ATTACHMENT_TYPES;
        if (key.equals(Keys.ENTITY_DATA_SERIALIZERS)) return (Registry<R>) ENTITY_DATA_SERIALIZERS;
        return null;
    }
}
