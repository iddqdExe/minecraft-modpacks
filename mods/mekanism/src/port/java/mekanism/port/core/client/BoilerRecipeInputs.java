package mekanism.port.core.client;

import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.Chemical;
import mekanism.port.neo.registries.datamaps.BoilerCoolantsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import org.jspecify.annotations.Nullable;

public record BoilerRecipeInputs(HolderLookup.RegistryLookup<Chemical> registry, BoilerCoolantsPayload payload) {
    private static @Nullable BoilerRecipeInputs current;

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("jei")) return;
        ClientPlayNetworking.registerGlobalReceiver(BoilerCoolantsPayload.TYPE, (payload, context) -> {
            var registry = context.player().level().registryAccess().lookupOrThrow(MekanismRegistries.Keys.CHEMICAL);
            current = new BoilerRecipeInputs(registry, payload);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> current = null);
    }

    public static @Nullable BoilerCoolantsPayload forRegistry(HolderLookup.RegistryLookup<Chemical> registry) {
        return current != null && current.registry == registry ? current.payload : null;
    }
}
