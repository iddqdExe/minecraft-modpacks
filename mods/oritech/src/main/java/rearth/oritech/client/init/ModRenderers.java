package rearth.oritech.client.init;

import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import rearth.oritech.Oritech;
import rearth.oritech.client.renderers.PortalEntityRenderer;
import rearth.oritech.client.renderers.blocks.*;
import rearth.oritech.init.BlockEntitiesContent;
import rearth.oritech.init.EntitiesContent;

public class ModRenderers {

    // Порт: было registerRenderers(EntityRenderersEvent.RegisterRenderers) NeoForge; теперь регистрация
    // через BlockEntityRendererRegistry/EntityRendererRegistry Fabric, вызов — из инициализации клиента.
    public static void register() {

        EntityRendererRegistry.register(EntitiesContent.PORTAL_ENTITY.get(), PortalEntityRenderer::new);

        // processing
        registerBlockEntityRenderer(BlockEntitiesContent.PULVERIZER.get(), ctx -> new MachineRenderer<>(ctx, "models/pulverizer"));
        registerBlockEntityRenderer(BlockEntitiesContent.FRAGMENT_FORGE.get(), ctx -> new MachineRenderer<>(ctx, "models/fragment_forge"));
        registerBlockEntityRenderer(BlockEntitiesContent.ASSEMBLER.get(), ctx -> new MachineRenderer<>(ctx, "models/assembler", false));
        registerBlockEntityRenderer(BlockEntitiesContent.FOUNDRY.get(), ctx -> new MachineRenderer<>(ctx, "models/foundry"));
        registerBlockEntityRenderer(BlockEntitiesContent.INDUSTRIAL_CHILLER.get(), ctx -> new MachineRenderer<>(ctx, "models/industrial_chiller"));
        registerBlockEntityRenderer(BlockEntitiesContent.CENTRIFUGE.get(), ctx -> new CentrifugeRenderer<>(ctx, "models/centrifuge"));
        registerBlockEntityRenderer(BlockEntitiesContent.ATOMIC_FORGE.get(), ctx -> new MachineRenderer<>(ctx, "models/atomic_forge"));
        registerBlockEntityRenderer(BlockEntitiesContent.POWERED_FURNACE.get(), ctx -> new MachineRenderer<>(ctx, "models/powered_furnace"));
        registerBlockEntityRenderer(BlockEntitiesContent.REFINERY.get(), ctx -> new RefineryRenderer<>(ctx, "models/refinery"));
        registerBlockEntityRenderer(BlockEntitiesContent.TAINTED_REFINERY.get(), ctx -> new TaintedRefineryRenderer<>(ctx, "models/tainted_refinery"));
        registerBlockEntityRenderer(BlockEntitiesContent.REFINERY_CHAMBER_MODULE.get(), ctx -> new MachineRenderer<>(ctx, "models/refinery_chamber_module"));

        registerBlockEntityRenderer(BlockEntitiesContent.CYBERNETIC_AUGMENTATION_CENTER_BLOCK.get(), ctx -> new MachineRenderer<>(ctx, "models/cybernetic_augmentation_center"));

        // generators
        registerBlockEntityRenderer(BlockEntitiesContent.BIO_GENERATOR.get(), ctx -> new MachineRenderer<>(ctx, "models/bio_generator"));
        registerBlockEntityRenderer(BlockEntitiesContent.BASIC_GENERATOR.get(), ctx -> new MachineRenderer<>(ctx, "models/basic_generator", false));
        registerBlockEntityRenderer(BlockEntitiesContent.FUEL_GENERATOR.get(), ctx -> new MachineRenderer<>(ctx, "models/fuel_generator"));
        registerBlockEntityRenderer(BlockEntitiesContent.LAVA_GENERATOR.get(), ctx -> new MachineRenderer<>(ctx, "models/lava_generator"));
        registerBlockEntityRenderer(BlockEntitiesContent.STEAM_ENGINE.get(), ctx -> new MachineRenderer<>(ctx, "models/steam_engine"));
        registerBlockEntityRenderer(BlockEntitiesContent.BIG_SOLAR.get(), ctx -> new SolarPanelRenderer<>(ctx, "models/big_solar_panel"));

        // interactions
        registerBlockEntityRenderer(BlockEntitiesContent.ENDERIC_LASER.get(), ctx -> new EndericLaserRenderer<>(ctx, "models/enderic_laser"));
        registerBlockEntityRenderer(BlockEntitiesContent.BEDROCK_EXTRACTOR.get(), ctx -> new MachineRenderer<>(ctx, "models/bedrock_extractor"));
        registerBlockEntityRenderer(BlockEntitiesContent.DRONE_PORT.get(), ctx -> new MachineRenderer<>(ctx, "models/drone_port"));
        registerBlockEntityRenderer(BlockEntitiesContent.TREE_CUTTER.get(), ctx -> new MachineRenderer<>(ctx, "models/tree_cutter"));
        registerBlockEntityRenderer(BlockEntitiesContent.STABILIZED_ENCHANTER.get(), ctx -> new MachineRenderer<>(ctx, "models/stabilized_enchanter"));
        registerBlockEntityRenderer(BlockEntitiesContent.PIPE_BOOSTER.get(), ctx -> new MachineRenderer<>(ctx, "models/pipe_booster"));
        registerBlockEntityRenderer(BlockEntitiesContent.ARCANE_CATALYST_BLOCK.get(), ctx -> new MachineRenderer<>(ctx, "models/arcane_catalyst"));
        registerBlockEntityRenderer(BlockEntitiesContent.PUMP.get(), ctx -> new MachineRenderer<>(ctx, "models/pump"));
        registerBlockEntityRenderer(BlockEntitiesContent.PLACER.get(), MachineGantryRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.DESTROYER.get(), MachineGantryRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.FERTILIZER.get(), MachineGantryRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.PORTABLE_TANK.get(), PortableTankRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.CREATIVE_TANK.get(), PortableTankRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.ADDON_SPLICER.get(), ctx -> new AddonSplicerBlockRenderer<>(ctx, "models/addon_splicer"));

        registerBlockEntityRenderer(BlockEntitiesContent.SPAWNER_CONTROLLER.get(), SpawnerControllerRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.PARTICLE_ACCELERATOR_BLOCK.get(), ParticleAcceleratorRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.BLACK_HOLE.get(), BlackHoleRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.ITEM_PIPE.get(), ItemPipeTransferRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.EQUIPMENT_CHARGER.get(), EquipmentChargerBlockRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.ENERGY_TRANSMISSION_POLE.get(), EnergyTransmissionPoleCableRenderer::new);
        registerBlockEntityRenderer(BlockEntitiesContent.SCHRODINGERS_SAFE_BLOCK.get(), ctx -> new SchrodingersSafeRenderer<>(ctx, "models/schrodingers_safe"));


        registerBlockEntityRenderer(BlockEntitiesContent.INDUSTRIAL_DOOR.get(), ctx -> new MachineRenderer<>(ctx, "models/industrial_door"));
        registerBlockEntityRenderer(BlockEntitiesContent.HANGAR_DOOR.get(), ctx -> new HangarDoorRenderer<>(ctx, "models/hangar_door"));

        Oritech.LOGGER.info("Registered Entities Renderers for " + Oritech.MOD_ID);


    }

    // Порт: та же сигнатура, что у RegisterRenderers.registerBlockEntityRenderer NeoForge, чтобы типы
    // лямбд выводились как в оригинале.
    private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
        BlockEntityRendererRegistry.register(type, provider);
    }

}
