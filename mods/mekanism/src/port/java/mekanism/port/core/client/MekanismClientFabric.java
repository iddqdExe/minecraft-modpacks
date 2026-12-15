package mekanism.port.core.client;

import fuzs.forgeconfigapiport.fabric.api.v5.client.ConfigScreenFactoryRegistry;
import mekanism.client.MekanismClient;
import mekanism.client.gui.GuiChemicalTank;
import mekanism.client.gui.GuiEnergyCube;
import mekanism.client.gui.GuiFluidTank;
import mekanism.client.gui.GuiLogisticalSorter;
import mekanism.client.gui.machine.GuiAdvancedElectricMachine;
import mekanism.client.gui.machine.GuiElectricMachine;
import mekanism.client.gui.machine.GuiElectricPump;
import mekanism.client.gui.machine.GuiElectrolyticSeparator;
import mekanism.client.gui.machine.GuiFactory;
import mekanism.client.gui.machine.GuiMetallurgicInfuser;
import mekanism.common.Mekanism;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.common.tile.base.TileEntityUpdateable;
import mekanism.common.tile.prefab.TileEntityAdvancedElectricMachine;
import mekanism.common.tile.prefab.TileEntityElectricMachine;
import mekanism.port.core.RecipeSerializersPayload;
import mekanism.port.neo.client.network.ClientPayloadHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

public final class MekanismClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigScreenFactoryRegistry.INSTANCE.register(Mekanism.MODID, ConfigurationScreen::new);
        ClientPayloadHandlers.registerAll();
        MachineModels.register();
        WorldRenderers.register();
        ClientConfigurationNetworking.registerGlobalReceiver(RecipeSerializersPayload.TYPE, (payload, context) -> {
            // Даже для ещё не использованных сериализаторов клиент уже знает свои кодеки.
            if (ClientConfigurationNetworking.canSend(RecipeSerializersPayload.TYPE)) {
                context.responseSender().sendPacket(new RecipeSerializersPayload(
                        BuiltInRegistries.RECIPE_SERIALIZER.keySet().stream().sorted().toList()));
            } else {
                payload.enableKnownSerializers();
            }
        });
        // NeoForge шлёт LevelEvent.Load и для клиентского мира. Без него у игрока, подключённого к чужому миру,
        // PlayerState остаётся без мира и падает на первом обновлении джетпака, маски или гравимодуля.
        // Событие Fabric срабатывает и при входе, и при смене измерения.
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
            if (level != null) {
                mekanism.port.neo.common.NeoForge.EVENT_BUS.post(new mekanism.port.neo.event.level.LevelEvent.Load(level));
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((tile, level) -> {
            if (tile instanceof TileEntityUpdateable updateable) updateable.onLoad();
        });
        var ticks = new mekanism.client.ClientTickHandler();
        mekanism.port.neo.common.ItemHooks.clientRegistries(() -> {
            var level = MekanismClient.tryGetClientWorld();
            return level == null ? null : level.registryAccess();
        });
        mekanism.port.neo.common.NeoForge.EVENT_BUS.register(mekanism.client.sound.SoundHandler.class);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(client -> ticks.onTick());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) ->
                ticks.onStartTracking(new mekanism.port.neo.event.entity.EntityJoinLevelEvent(entity, level)));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(Mekanism.rl("status"),
                mekanism.client.render.hud.MekanismStatusOverlay.INSTANCE);
        mekanism.client.render.MekanismRenderPipelines.registerPipelines();
        mekanism.client.key.MekanismKeyHandler.registerKeybindings();
        // Временно отключено до переноса 27 расширений RecipeBookType.
        Mekanism.hooks.recipeBookDisabledChecks.add(() -> true);
        MenuScreens.register(MekanismContainerTypes.METALLURGIC_INFUSER.value(), GuiMetallurgicInfuser::new);
        MenuScreens.register(MekanismContainerTypes.ENERGY_CUBE.value(), GuiEnergyCube::new);
        MenuScreens.register(MekanismContainerTypes.FLUID_TANK.value(), GuiFluidTank::new);
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_TANK.value(), GuiChemicalTank::new);
        MenuScreens.register(MekanismContainerTypes.LOGISTICAL_SORTER.value(), GuiLogisticalSorter::new);
        MenuScreens.register(MekanismContainerTypes.ELECTRIC_PUMP.value(), GuiElectricPump::new);
        MenuScreens.register(MekanismContainerTypes.ELECTROLYTIC_SEPARATOR.value(), GuiElectrolyticSeparator::new);
        registerAdvancedElectric(MekanismContainerTypes.PURIFICATION_CHAMBER);
        registerElectric(MekanismContainerTypes.CRUSHER);
        registerElectric(MekanismContainerTypes.ENRICHMENT_CHAMBER);
        registerElectric(MekanismContainerTypes.ENERGIZED_SMELTER);
        MenuScreens.register(MekanismContainerTypes.FACTORY.value(), GuiFactory::new);
        registerAdvancedElectric(MekanismContainerTypes.CHEMICAL_INJECTION_CHAMBER);
        registerAdvancedElectric(MekanismContainerTypes.OSMIUM_COMPRESSOR);
        MachineScreens.register();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> MekanismClient.onJoinServer(handler.getConnection()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Lightning.reset();
            MekanismClient.onLeaveServer();
            mekanism.port.ChemicalLifecycle.disconnect();
        });
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> MekanismRecipeType.clearCache());
    }

    private static <T extends TileEntityElectricMachine<?, ?>, C extends MekanismTileContainer<T>> void registerElectric(
            ContainerTypeRegistryObject<C> type) {
        MenuScreens.<C, GuiElectricMachine<T, C>>register(type.value(), GuiElectricMachine::new);
    }

    private static <T extends TileEntityAdvancedElectricMachine<?, ?>, C extends MekanismTileContainer<T>> void registerAdvancedElectric(
            ContainerTypeRegistryObject<C> type) {
        MenuScreens.<C, GuiAdvancedElectricMachine<T, C>>register(type.value(), GuiAdvancedElectricMachine::new);
    }
}
