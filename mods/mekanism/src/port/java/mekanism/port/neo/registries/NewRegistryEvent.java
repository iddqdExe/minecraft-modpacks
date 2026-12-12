package mekanism.port.neo.registries;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** FabricRegistryBuilder уже поместил статический реестр в корневой при создании. */
public final class NewRegistryEvent {
    public void register(Registry<?> registry) {
        if (BuiltInRegistries.REGISTRY.getValue(registry.key().identifier()) != registry) {
            throw new IllegalStateException("Missing Fabric registry " + registry.key());
        }
    }
}
