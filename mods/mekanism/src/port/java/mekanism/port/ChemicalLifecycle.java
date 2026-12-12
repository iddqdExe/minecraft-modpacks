package mekanism.port;

import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.ChemicalResource;
import mekanism.port.neo.server.ServerLifecycleHooks;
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

    // Локальный клиент и встроенный сервер делят статические поля, но не реестры.
    static void tagsLoaded(RegistryAccess registries, boolean client, boolean localServer) {
        if (!client || !localServer) bind(registries);
    }

    public static void disconnect() {
        if (ServerLifecycleHooks.getCurrentServer() == null) clear();
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> bind(server.registryAccess()));
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
                tagsLoaded(registries, client, ServerLifecycleHooks.getCurrentServer() != null));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
    }

    public static void clear() { empty().clearEmptyHolder(); }
}
