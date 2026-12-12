package mekanism.port.core.client;

import mekanism.client.gui.GuiBoilerStats;
import mekanism.client.gui.GuiDimensionalStabilizer;
import mekanism.client.gui.GuiDynamicTank;
import mekanism.client.gui.GuiInductionMatrix;
import mekanism.client.gui.GuiLaserAmplifier;
import mekanism.client.gui.GuiLaserTractorBeam;
import mekanism.client.gui.GuiMatrixStats;
import mekanism.client.gui.GuiModificationStation;
import mekanism.client.gui.GuiPersonalStorageTile;
import mekanism.client.gui.GuiQuantumEntangloporter;
import mekanism.client.gui.GuiSPS;
import mekanism.client.gui.GuiSecurityDesk;
import mekanism.client.gui.GuiTeleporter;
import mekanism.client.gui.GuiThermalEvaporationController;
import mekanism.client.gui.GuiThermoelectricBoiler;
import mekanism.client.gui.machine.GuiAntiprotonicNucleosynthesizer;
import mekanism.client.gui.machine.GuiChemicalCrystallizer;
import mekanism.client.gui.machine.GuiChemicalDissolutionChamber;
import mekanism.client.gui.machine.GuiChemicalInfuser;
import mekanism.client.gui.machine.GuiChemicalOxidizer;
import mekanism.client.gui.machine.GuiChemicalWasher;
import mekanism.client.gui.machine.GuiCombiner;
import mekanism.client.gui.machine.GuiDigitalMiner;
import mekanism.client.gui.machine.GuiDigitalMinerConfig;
import mekanism.client.gui.machine.GuiFluidicPlenisher;
import mekanism.client.gui.machine.GuiFormulaicAssemblicator;
import mekanism.client.gui.machine.GuiFuelwoodHeater;
import mekanism.client.gui.machine.GuiIsotopicCentrifuge;
import mekanism.client.gui.machine.GuiNutritionalLiquifier;
import mekanism.client.gui.machine.GuiOredictionificator;
import mekanism.client.gui.machine.GuiPRC;
import mekanism.client.gui.machine.GuiPaintingMachine;
import mekanism.client.gui.machine.GuiPigmentExtractor;
import mekanism.client.gui.machine.GuiPigmentMixer;
import mekanism.client.gui.machine.GuiPrecisionSawmill;
import mekanism.client.gui.machine.GuiResistiveHeater;
import mekanism.client.gui.machine.GuiRotaryCondensentrator;
import mekanism.client.gui.machine.GuiSeismicVibrator;
import mekanism.client.gui.machine.GuiSolarNeutronActivator;
import mekanism.client.gui.qio.GuiQIODashboard;
import mekanism.client.gui.qio.GuiQIODriveArray;
import mekanism.client.gui.qio.GuiQIOExporter;
import mekanism.client.gui.qio.GuiQIOImporter;
import mekanism.client.gui.qio.GuiQIORedstoneAdapter;
import mekanism.client.gui.qio.GuiQIOTileFrequencySelect;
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

        MenuScreens.register(MekanismContainerTypes.COMBINER.value(), GuiCombiner::new);
        MenuScreens.register(MekanismContainerTypes.DIGITAL_MINER.value(), GuiDigitalMiner::new);
        MenuScreens.register(MekanismContainerTypes.DYNAMIC_TANK.value(), GuiDynamicTank::new);
        MenuScreens.register(MekanismContainerTypes.FLUIDIC_PLENISHER.value(), GuiFluidicPlenisher::new);
        MenuScreens.register(MekanismContainerTypes.FORMULAIC_ASSEMBLICATOR.value(), GuiFormulaicAssemblicator::new);
        MenuScreens.register(MekanismContainerTypes.LASER_AMPLIFIER.value(), GuiLaserAmplifier::new);
        MenuScreens.register(MekanismContainerTypes.LASER_TRACTOR_BEAM.value(), GuiLaserTractorBeam::new);
        MenuScreens.register(MekanismContainerTypes.OREDICTIONIFICATOR.value(), GuiOredictionificator::new);
        MenuScreens.register(MekanismContainerTypes.PRECISION_SAWMILL.value(), GuiPrecisionSawmill::new);
        MenuScreens.register(MekanismContainerTypes.QUANTUM_ENTANGLOPORTER.value(), GuiQuantumEntangloporter::new);
        MenuScreens.register(MekanismContainerTypes.SECURITY_DESK.value(), GuiSecurityDesk::new);
        MenuScreens.register(MekanismContainerTypes.MODIFICATION_STATION.value(), GuiModificationStation::new);
        MenuScreens.register(MekanismContainerTypes.ISOTOPIC_CENTRIFUGE.value(), GuiIsotopicCentrifuge::new);
        MenuScreens.register(MekanismContainerTypes.NUTRITIONAL_LIQUIFIER.value(), GuiNutritionalLiquifier::new);
        MenuScreens.register(MekanismContainerTypes.ANTIPROTONIC_NUCLEOSYNTHESIZER.value(), GuiAntiprotonicNucleosynthesizer::new);
        MenuScreens.register(MekanismContainerTypes.PIGMENT_EXTRACTOR.value(), GuiPigmentExtractor::new);
        MenuScreens.register(MekanismContainerTypes.PIGMENT_MIXER.value(), GuiPigmentMixer::new);
        MenuScreens.register(MekanismContainerTypes.PAINTING_MACHINE.value(), GuiPaintingMachine::new);
        MenuScreens.register(MekanismContainerTypes.SEISMIC_VIBRATOR.value(), GuiSeismicVibrator::new);
        MenuScreens.register(MekanismContainerTypes.TELEPORTER.value(), GuiTeleporter::new);
        MenuScreens.register(MekanismContainerTypes.SPS.value(), GuiSPS::new);
        MenuScreens.register(MekanismContainerTypes.DIMENSIONAL_STABILIZER.value(), GuiDimensionalStabilizer::new);
        MenuScreens.register(MekanismContainerTypes.INDUCTION_MATRIX.value(), GuiInductionMatrix::new);
        MenuScreens.register(MekanismContainerTypes.THERMOELECTRIC_BOILER.value(), GuiThermoelectricBoiler::new);
        MenuScreens.register(MekanismContainerTypes.PERSONAL_STORAGE_BLOCK.value(), GuiPersonalStorageTile::new);
        MenuScreens.register(MekanismContainerTypes.DIGITAL_MINER_CONFIG.value(), GuiDigitalMinerConfig::new);
        MenuScreens.register(MekanismContainerTypes.BOILER_STATS.value(), GuiBoilerStats::new);
        MenuScreens.register(MekanismContainerTypes.MATRIX_STATS.value(), GuiMatrixStats::new);

        MenuScreens.register(MekanismContainerTypes.QIO_DRIVE_ARRAY.value(), GuiQIODriveArray::new);
        MenuScreens.register(MekanismContainerTypes.QIO_DASHBOARD.value(), GuiQIODashboard::new);
        MenuScreens.register(MekanismContainerTypes.QIO_IMPORTER.value(), GuiQIOImporter::new);
        MenuScreens.register(MekanismContainerTypes.QIO_EXPORTER.value(), GuiQIOExporter::new);
        MenuScreens.register(MekanismContainerTypes.QIO_REDSTONE_ADAPTER.value(), GuiQIORedstoneAdapter::new);
        MenuScreens.register(MekanismContainerTypes.QIO_FREQUENCY_SELECT_TILE.value(), GuiQIOTileFrequencySelect::new);
    }
}
