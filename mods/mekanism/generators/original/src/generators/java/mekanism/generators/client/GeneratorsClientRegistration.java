package mekanism.generators.client;

import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.generators.client.gui.GuiBioGenerator;
import mekanism.generators.client.gui.GuiFissionReactor;
import mekanism.generators.client.gui.GuiFissionReactorLogicAdapter;
import mekanism.generators.client.gui.GuiFissionReactorStats;
import mekanism.generators.client.gui.GuiFusionReactorController;
import mekanism.generators.client.gui.GuiFusionReactorFuel;
import mekanism.generators.client.gui.GuiFusionReactorHeat;
import mekanism.generators.client.gui.GuiFusionReactorLogicAdapter;
import mekanism.generators.client.gui.GuiFusionReactorStats;
import mekanism.generators.client.gui.GuiGasGenerator;
import mekanism.generators.client.gui.GuiHeatGenerator;
import mekanism.generators.client.gui.GuiIndustrialTurbine;
import mekanism.generators.client.gui.GuiSolarGenerator;
import mekanism.generators.client.gui.GuiTurbineStats;
import mekanism.generators.client.gui.GuiWindGenerator;
import mekanism.generators.client.render.RenderBioGenerator;
import mekanism.generators.client.render.RenderFissionReactor;
import mekanism.generators.client.render.RenderFusionReactor;
import mekanism.generators.client.render.RenderIndustrialTurbine;
import mekanism.generators.client.render.RenderTurbineRotor;
import mekanism.generators.client.render.RenderWindGenerator;
import mekanism.generators.client.model.ModelTurbine;
import mekanism.generators.client.render.item.RenderWindGeneratorItem;
import mekanism.generators.common.MekanismGenerators;
import mekanism.generators.common.registries.GeneratorsFluids;
import mekanism.generators.common.registries.GeneratorsTileEntityTypes;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import mekanism.generators.common.registries.GeneratorsContainerTypes;
import mekanism.port.generators.client.WindModels;
import mekanism.port.generators.mixin.SpecialModelsAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import mekanism.generators.common.tile.TileEntityAdvancedSolarGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.client.gui.screens.MenuScreens;

public class GeneratorsClientRegistration implements ClientModInitializer {

    @SuppressWarnings("Convert2MethodRef")
    @Override
    public void onInitializeClient() {
        WindModels.register();
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(MekanismGenerators.rl("gui_colors"),
              (ResourceManagerReloadListener) _ -> GeneratorsSpecialColors.GUI_OBJECTS.parse(MekanismGenerators.rl("textures/colormap/gui_objects.png")));
        for (var entry : GeneratorsFluids.FLUIDS.getEntries()) {
            var type = entry.getFluidType();
            FluidRenderingRegistry.register(entry.get(), entry.getFlowingFluid().get(), new FluidModel.Unbaked(
                  new Material(type.stillTexture), new Material(type.flowingTexture), new Material(type.overlayTexture), _ -> type.color));
        }
        SpecialModelsAccessor.mekanismgenerators$types().put(MekanismGenerators.rl("wind_generator_model"), RenderWindGeneratorItem.Unbaked.MAP_CODEC);
        ModelLayerRegistry.registerModelLayer(ModelTurbine.TURBINE_LAYER, ModelTurbine::createLayerDefinition);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.BIO_GENERATOR.get(), _ -> new RenderBioGenerator());
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.FUSION_REACTOR_CONTROLLER.get(), _ -> new RenderFusionReactor());
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.WIND_GENERATOR.get(), _ -> new RenderWindGenerator());
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.TURBINE_ROTOR.get(), RenderTurbineRotor::new);
        BlockEntityRendererProvider<TileEntityFissionReactorCasing, RenderFissionReactor.FissionRenderState> fission = _ -> new RenderFissionReactor();
        BlockEntityRendererProvider<TileEntityTurbineCasing, RenderIndustrialTurbine.TurbineRenderState> turbine = _ -> new RenderIndustrialTurbine();
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.FISSION_REACTOR_CASING.get(), fission);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.FISSION_REACTOR_PORT.get(), fission);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.FISSION_REACTOR_LOGIC_ADAPTER.get(), fission);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.TURBINE_CASING.get(), turbine);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.TURBINE_VALVE.get(), turbine);
        BlockEntityRendererRegistry.register(GeneratorsTileEntityTypes.TURBINE_VENT.get(), turbine);

        MenuScreens.register(GeneratorsContainerTypes.BIO_GENERATOR.value(), GuiBioGenerator::new);
        MenuScreens.register(GeneratorsContainerTypes.GAS_BURNING_GENERATOR.value(), GuiGasGenerator::new);
        MenuScreens.register(GeneratorsContainerTypes.HEAT_GENERATOR.value(), GuiHeatGenerator::new);
        MenuScreens.register(GeneratorsContainerTypes.INDUSTRIAL_TURBINE.value(), GuiIndustrialTurbine::new);
        MenuScreens.register(GeneratorsContainerTypes.FISSION_REACTOR.value(), GuiFissionReactor::new);
        MenuScreens.register(GeneratorsContainerTypes.FISSION_REACTOR_STATS.value(), GuiFissionReactorStats::new);
        MenuScreens.register(GeneratorsContainerTypes.FISSION_REACTOR_LOGIC_ADAPTER.value(), GuiFissionReactorLogicAdapter::new);
        MenuScreens.register(GeneratorsContainerTypes.FUSION_REACTOR_CONTROLLER.value(), GuiFusionReactorController::new);
        MenuScreens.register(GeneratorsContainerTypes.FUSION_REACTOR_FUEL.value(), GuiFusionReactorFuel::new);
        MenuScreens.register(GeneratorsContainerTypes.FUSION_REACTOR_HEAT.value(), GuiFusionReactorHeat::new);
        MenuScreens.register(GeneratorsContainerTypes.FUSION_REACTOR_LOGIC_ADAPTER.value(), GuiFusionReactorLogicAdapter::new);
        MenuScreens.register(GeneratorsContainerTypes.FUSION_REACTOR_STATS.value(), GuiFusionReactorStats::new);
        // for some reason java is unable to infer the types with this generics structure, so we include constructor signature ourselves
        MenuScreens.register(GeneratorsContainerTypes.SOLAR_GENERATOR.value(), (MekanismTileContainer<TileEntitySolarGenerator> container, Inventory inv, Component title) -> new GuiSolarGenerator<>(container, inv, title));
        MenuScreens.register(GeneratorsContainerTypes.ADVANCED_SOLAR_GENERATOR.value(), (MekanismTileContainer<TileEntityAdvancedSolarGenerator> container, Inventory inv, Component title) -> new GuiSolarGenerator<>(container, inv, title));
        MenuScreens.register(GeneratorsContainerTypes.TURBINE_STATS.value(), GuiTurbineStats::new);
        MenuScreens.register(GeneratorsContainerTypes.WIND_GENERATOR.value(), GuiWindGenerator::new);
    }
}