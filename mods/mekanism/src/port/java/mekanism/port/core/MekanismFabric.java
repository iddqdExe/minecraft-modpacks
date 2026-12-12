package mekanism.port.core;

import mekanism.common.Mekanism;
import mekanism.port.fml.ModList;
import mekanism.port.fml.ModLoader;
import mekanism.port.fml.event.lifecycle.FMLCommonSetupEvent;
import mekanism.port.fml.event.lifecycle.InterModEnqueueEvent;
import mekanism.port.neo.capabilities.RegisterCapabilitiesEvent;
import mekanism.port.neo.common.CommonHooks;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.common.world.chunk.RegisterTicketControllersEvent;
import mekanism.port.neo.event.RegisterCauldronInteractionEvent;
import mekanism.port.neo.event.RegisterTooltipAppendersEvent;
import mekanism.port.neo.event.entity.EntityAttributeCreationEvent;
import mekanism.port.neo.event.entity.RegisterSpawnPlacementsEvent;
import mekanism.port.neo.fluids.crafting.display.FluidStackSlotDisplay;
import mekanism.port.neo.network.event.RegisterPayloadHandlersEvent;
import mekanism.port.neo.registries.DeferredRegister;
import mekanism.port.neo.registries.NewDatapackRegistryEvent;
import mekanism.port.neo.registries.NewRegistryEvent;
import mekanism.port.neo.registries.datamaps.DataMaps;
import mekanism.port.neo.registries.datamaps.RegisterDataMapTypesEvent;
import mekanism.port.neo.server.ServerLifecycleHooks;
import mekanism.port.neo.server.permission.events.PermissionGatherEvent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;

public final class MekanismFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        var container = ModList.get().getModContainerById(Mekanism.MODID).orElseThrow();
        container.bindConfigEvents();
        var bus = ModLoader.BUS;
        ServerLifecycleHooks.register();
        FluidStackSlotDisplay.register();
        new Mekanism(container, bus);
        bus.post(new NewRegistryEvent());
        bus.post(new NewDatapackRegistryEvent());
        DeferredRegister.registerPending(bus);
        bus.post(new RegisterDataMapTypesEvent());
        DataMaps.init();
        bus.post(new EntityAttributeCreationEvent());
        bus.post(new RegisterSpawnPlacementsEvent());
        bus.post(new RegisterTooltipAppendersEvent());
        bus.post(new RegisterCapabilitiesEvent());
        bus.post(new RegisterCauldronInteractionEvent.Interaction());
        bus.post(new RegisterTicketControllersEvent());
        NeoForge.EVENT_BUS.post(new PermissionGatherEvent.Nodes());
        CommonHooks.init();
        mekanism.port.neo.common.ItemHooks.register();
        TileLifecycle.register();
        ServerEvents.register();
        RegisterPayloadHandlersEvent.register(bus);
        synchronizeRecipes();
        bus.post(new FMLCommonSetupEvent()).runTasks();
        bus.post(new InterModEnqueueEvent());
    }

    private static void synchronizeRecipes() {
        // Fabric публикует рецепты по сериализатору. Обёртка переплавки и сборочный стол требуют ванильных рецептов.
        BuiltInRegistries.RECIPE_SERIALIZER.entrySet().forEach(entry -> {
            var id = entry.getKey().identifier();
            if (id.getNamespace().equals(Mekanism.MODID) || id.getNamespace().equals("minecraft") &&
                    (id.getPath().equals("smelting") || id.getPath().startsWith("crafting_"))) {
                RecipeSynchronization.synchronizeRecipeSerializer(entry.getValue());
            }
        });
    }
}
