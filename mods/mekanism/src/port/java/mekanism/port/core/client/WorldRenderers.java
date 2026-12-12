package mekanism.port.core.client;

import mekanism.client.model.blockstate.TransmitterBlockStateModel;
import mekanism.client.render.item.TransmitterTypeDecorator;
import mekanism.client.render.tileentity.RenderBin;
import mekanism.client.render.tileentity.RenderDigitalMiner;
import mekanism.client.render.tileentity.RenderDimensionalStabilizer;
import mekanism.client.render.tileentity.RenderDynamicTank;
import mekanism.client.render.tileentity.RenderIndustrialAlarm;
import mekanism.client.render.tileentity.RenderNutritionalLiquifier;
import mekanism.client.render.tileentity.RenderPersonalChest;
import mekanism.client.render.tileentity.RenderPigmentMixer;
import mekanism.client.render.tileentity.RenderSPS;
import mekanism.client.render.tileentity.RenderSeismicVibrator;
import mekanism.client.render.tileentity.RenderTeleporter;
import mekanism.client.render.tileentity.RenderThermalEvaporationPlant;
import mekanism.client.render.tileentity.RenderThermoelectricBoiler;
import mekanism.client.render.transmitter.RenderLogisticalTransporter;
import mekanism.client.render.transmitter.RenderMechanicalPipe;
import mekanism.client.render.transmitter.RenderPressurizedTube;
import mekanism.client.render.transmitter.RenderThermodynamicConductor;
import mekanism.client.render.transmitter.RenderUniversalCable;
import mekanism.client.render.transmitter.TransmitterContentsManager;
import mekanism.common.Mekanism;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismTileEntityTypes;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** Регистрация моделей и рендереров мира отдельно от экранов и обработчиков ввода. */
public final class WorldRenderers {
    public static final BlockStateModelPartHelper TRANSPORTER_BOX = new BlockStateModelPartHelper(Mekanism.rl("block/transporter_box"));

    public static final BlockStateModelPartHelper ALARM_BULB = new BlockStateModelPartHelper(Mekanism.rl("block/industrial_alarm_active_bulb"));
    public static final BlockStateModelPartHelper LIQUIFIER_BLADE = new BlockStateModelPartHelper(Mekanism.rl("block/liquifier_blade"));
    public static final BlockStateModelPartHelper VIBRATOR_SHAFT = new BlockStateModelPartHelper(Mekanism.rl("block/vibrator_shaft"));
    public static final BlockStateModelPartHelper PIGMENT_MIXER_SHAFT = new BlockStateModelPartHelper(Mekanism.rl("block/pigment_mixer_shaft"));

    private WorldRenderers() {}

    static void register() {
        CustomUnbakedBlockStateModel.register(TransmitterBlockStateModel.Unbaked.ID, TransmitterBlockStateModel.Unbaked.MAP_CODEC);
        TransmitterTypeDecorator.registerDecorators(MekanismBlocks.BASIC_PRESSURIZED_TUBE, MekanismBlocks.ADVANCED_PRESSURIZED_TUBE,
              MekanismBlocks.ELITE_PRESSURIZED_TUBE, MekanismBlocks.ULTIMATE_PRESSURIZED_TUBE, MekanismBlocks.BASIC_THERMODYNAMIC_CONDUCTOR,
              MekanismBlocks.ADVANCED_THERMODYNAMIC_CONDUCTOR, MekanismBlocks.ELITE_THERMODYNAMIC_CONDUCTOR, MekanismBlocks.ULTIMATE_THERMODYNAMIC_CONDUCTOR,
              MekanismBlocks.BASIC_UNIVERSAL_CABLE, MekanismBlocks.ADVANCED_UNIVERSAL_CABLE, MekanismBlocks.ELITE_UNIVERSAL_CABLE, MekanismBlocks.ULTIMATE_UNIVERSAL_CABLE);
        registerMachines();
        WorldEffects.register();
        TransmitterGeometry.register();
        TransmitterContentsManager.register();
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_UNIVERSAL_CABLE.get(), _ -> new RenderUniversalCable());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_MECHANICAL_PIPE.get(), _ -> new RenderMechanicalPipe());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_PRESSURIZED_TUBE.get(), _ -> new RenderPressurizedTube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_THERMODYNAMIC_CONDUCTOR.get(), _ -> new RenderThermodynamicConductor());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_LOGISTICAL_TRANSPORTER.get(), RenderLogisticalTransporter::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_UNIVERSAL_CABLE.get(), _ -> new RenderUniversalCable());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_MECHANICAL_PIPE.get(), _ -> new RenderMechanicalPipe());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_PRESSURIZED_TUBE.get(), _ -> new RenderPressurizedTube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_THERMODYNAMIC_CONDUCTOR.get(), _ -> new RenderThermodynamicConductor());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_LOGISTICAL_TRANSPORTER.get(), RenderLogisticalTransporter::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_UNIVERSAL_CABLE.get(), _ -> new RenderUniversalCable());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_MECHANICAL_PIPE.get(), _ -> new RenderMechanicalPipe());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_PRESSURIZED_TUBE.get(), _ -> new RenderPressurizedTube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_THERMODYNAMIC_CONDUCTOR.get(), _ -> new RenderThermodynamicConductor());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_LOGISTICAL_TRANSPORTER.get(), RenderLogisticalTransporter::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_UNIVERSAL_CABLE.get(), _ -> new RenderUniversalCable());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_MECHANICAL_PIPE.get(), _ -> new RenderMechanicalPipe());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_PRESSURIZED_TUBE.get(), _ -> new RenderPressurizedTube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_THERMODYNAMIC_CONDUCTOR.get(), _ -> new RenderThermodynamicConductor());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_LOGISTICAL_TRANSPORTER.get(), RenderLogisticalTransporter::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.RESTRICTIVE_TRANSPORTER.get(), RenderLogisticalTransporter::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.DIVERSION_TRANSPORTER.get(), RenderLogisticalTransporter::new);
    }

    private static void registerMachines() {
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BOILER_CASING.get(), _ -> new RenderThermoelectricBoiler<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BOILER_VALVE.get(), _ -> new RenderThermoelectricBoiler<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.DYNAMIC_TANK.get(), _ -> new RenderDynamicTank<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.DYNAMIC_VALVE.get(), _ -> new RenderDynamicTank<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.DIGITAL_MINER.get(), _ -> new RenderDigitalMiner());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.DIMENSIONAL_STABILIZER.get(), _ -> new RenderDimensionalStabilizer());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.PERSONAL_CHEST.get(), RenderPersonalChest::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.NUTRITIONAL_LIQUIFIER.get(), RenderNutritionalLiquifier::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.PIGMENT_MIXER.get(), _ -> new RenderPigmentMixer());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.SEISMIC_VIBRATOR.get(), _ -> new RenderSeismicVibrator());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.TELEPORTER.get(), _ -> new RenderTeleporter());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.THERMAL_EVAPORATION_CONTROLLER.get(), _ -> new RenderThermalEvaporationPlant());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.INDUSTRIAL_ALARM.get(), _ -> new RenderIndustrialAlarm());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.SPS_CASING.get(), _ -> new RenderSPS<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.SPS_PORT.get(), _ -> new RenderSPS<>());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_BIN.get(), RenderBin::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_BIN.get(), RenderBin::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_BIN.get(), RenderBin::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_BIN.get(), RenderBin::new);
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.CREATIVE_BIN.get(), RenderBin::new);
    }
}
