package mekanism.port;

import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.ChemicalResource;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.RegistryAccess;

/** Время жизни ссылки на пустую запись совпадает со временем жизни реестра мира. */
public final class ChemicalLifecycle {
    private ChemicalLifecycle() {}

    private static ChemicalResource.EmptyChemicalResource empty() {
        return (ChemicalResource.EmptyChemicalResource) ChemicalResource.EMPTY;
    }

    private static void bind(RegistryAccess registries) {
        registries.lookup(MekanismRegistries.Keys.CHEMICAL).ifPresent(empty()::updateEmptyHolder);
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> bind(server.registryAccess()));
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> bind(registries));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
    }

    public static void clear() { empty().clearEmptyHolder(); }
}
