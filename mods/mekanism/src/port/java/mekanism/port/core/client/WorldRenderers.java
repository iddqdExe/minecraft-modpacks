package mekanism.port.core.client;

import mekanism.client.model.blockstate.TransmitterBlockStateModel;
import mekanism.client.render.transmitter.RenderLogisticalTransporter;
import mekanism.client.render.transmitter.RenderMechanicalPipe;
import mekanism.client.render.transmitter.RenderPressurizedTube;
import mekanism.client.render.transmitter.RenderThermodynamicConductor;
import mekanism.client.render.transmitter.RenderUniversalCable;
import mekanism.client.render.transmitter.TransmitterContentsManager;
import mekanism.common.Mekanism;
import mekanism.common.registries.MekanismTileEntityTypes;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** Регистрация моделей и рендереров мира отдельно от экранов и обработчиков ввода. */
public final class WorldRenderers {
    public static final BlockStateModelPartHelper TRANSPORTER_BOX = new BlockStateModelPartHelper(Mekanism.rl("block/transporter_box"));

    private WorldRenderers() {}

    static void register() {
        CustomUnbakedBlockStateModel.register(TransmitterBlockStateModel.Unbaked.ID, TransmitterBlockStateModel.Unbaked.MAP_CODEC);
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
}
