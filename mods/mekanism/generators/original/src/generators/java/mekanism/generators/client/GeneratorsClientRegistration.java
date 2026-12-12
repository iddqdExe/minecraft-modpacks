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
import mekanism.generators.common.registries.GeneratorsContainerTypes;
import mekanism.generators.common.tile.TileEntityAdvancedSolarGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class GeneratorsClientRegistration implements ClientModInitializer {

    @SuppressWarnings("Convert2MethodRef")
    @Override
    public void onInitializeClient() {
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