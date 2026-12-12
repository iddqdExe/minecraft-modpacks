package mekanism.port.core.client;

import mekanism.client.gui.GuiThermalEvaporationController;
import mekanism.client.gui.machine.GuiChemicalCrystallizer;
import mekanism.client.gui.machine.GuiChemicalDissolutionChamber;
import mekanism.client.gui.machine.GuiChemicalInfuser;
import mekanism.client.gui.machine.GuiChemicalOxidizer;
import mekanism.client.gui.machine.GuiChemicalWasher;
import mekanism.client.gui.machine.GuiFuelwoodHeater;
import mekanism.client.gui.machine.GuiPRC;
import mekanism.client.gui.machine.GuiResistiveHeater;
import mekanism.client.gui.machine.GuiRotaryCondensentrator;
import mekanism.client.gui.machine.GuiSolarNeutronActivator;
import mekanism.common.registries.MekanismContainerTypes;
import net.minecraft.client.gui.screens.MenuScreens;

final class MachineScreens {
    private MachineScreens() {}

    static void register() {
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_CRYSTALLIZER.value(), GuiChemicalCrystallizer::new);
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_DISSOLUTION_CHAMBER.value(), GuiChemicalDissolutionChamber::new);
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_INFUSER.value(), GuiChemicalInfuser::new);
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_OXIDIZER.value(), GuiChemicalOxidizer::new);
        MenuScreens.register(MekanismContainerTypes.CHEMICAL_WASHER.value(), GuiChemicalWasher::new);
        MenuScreens.register(MekanismContainerTypes.FUELWOOD_HEATER.value(), GuiFuelwoodHeater::new);
        MenuScreens.register(MekanismContainerTypes.PRESSURIZED_REACTION_CHAMBER.value(), GuiPRC::new);
        MenuScreens.register(MekanismContainerTypes.RESISTIVE_HEATER.value(), GuiResistiveHeater::new);
        MenuScreens.register(MekanismContainerTypes.ROTARY_CONDENSENTRATOR.value(), GuiRotaryCondensentrator::new);
        MenuScreens.register(MekanismContainerTypes.SOLAR_NEUTRON_ACTIVATOR.value(), GuiSolarNeutronActivator::new);
        MenuScreens.register(MekanismContainerTypes.THERMAL_EVAPORATION_CONTROLLER.value(), GuiThermalEvaporationController::new);
    }
}
