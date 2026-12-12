package mekanism.port.core.client;

import com.mojang.serialization.MapCodec;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import mekanism.client.ModelUtil;
import mekanism.client.model.blockstate.EnergyCubeModel;
import mekanism.client.model.blockstate.QIODriveArrayBlockStateModel;
import mekanism.client.model.blockstate.QIORedstoneAdapterModel;
import mekanism.client.model.energycube.EnergyCubeBaseGeometry;
import mekanism.client.model.item.ComponentItemModel;
import mekanism.client.model.item.QIODriveArrayItemModel;
import mekanism.client.model.itemtint.ColorComponent;
import mekanism.client.model.itemtint.ColorModulationTint;
import mekanism.client.model.props.ClientRadiationScale;
import mekanism.client.model.props.ConfigCardEncoded;
import mekanism.client.model.props.CraftingFormulaStatus;
import mekanism.client.render.item.RenderRobitItem;
import mekanism.client.render.item.block.FoilableBlockModelRenderState;
import mekanism.client.render.item.block.RenderEnergyCubeItem;
import mekanism.client.render.item.block.RenderFluidTankItem;
import mekanism.client.render.tileentity.RenderEnergyCube;
import mekanism.client.render.tileentity.RenderFluidTank;
import mekanism.common.Mekanism;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismFluids;
import mekanism.common.registries.MekanismTileEntityTypes;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.tile.qio.QIOBlockTintSource;
import mekanism.common.tile.transmitter.LogisticalTransporterBlockTintSource;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Клиентские регистрации оригинального ClientRegistration для Fabric. */
public final class MachineModels {
    public static final BlockStateModelPartHelper ENERGY_CORE = new BlockStateModelPartHelper(Mekanism.rl("block/energy_core"));

    private MachineModels() {}

    public static void register() {
        CustomUnbakedBlockStateModel.register(EnergyCubeModel.Unbaked.ID, EnergyCubeModel.Unbaked.MAP_CODEC);
        CustomUnbakedBlockStateModel.register(QIORedstoneAdapterModel.Unbaked.ID, QIORedstoneAdapterModel.Unbaked.MAP_CODEC);
        CustomUnbakedBlockStateModel.register(Mekanism.rl("qio_drive"), QIODriveArrayBlockStateModel.Unbaked.MAP_CODEC);
        UnbakedModelDeserializer.register(Mekanism.rl("energy_cube"), (json, context) -> {
            var base = CuboidModel.fromStream(new StringReader(json.toString()));
            return new CuboidModel(EnergyCubeBaseGeometry.parse(json, context), base.guiLight(), base.ambientOcclusion(),
                  base.transforms(), base.textureSlots(), base.parent());
        });
        ItemModels.ID_MAPPER.put(Mekanism.rl("component_item"), ComponentItemModel.Unbaked.MAP_CODEC);
        ItemModels.ID_MAPPER.put(Mekanism.rl("qio_drive_item"), QIODriveArrayItemModel.Unbaked.MAP_CODEC);
        ItemModels.ID_MAPPER.put(Mekanism.rl("fluid_container"), Bucket.CODEC);
        SpecialModelRenderers.ID_MAPPER.put(Mekanism.rl("energy_cube"), RenderEnergyCubeItem.Unbaked.MAP_CODEC);
        SpecialModelRenderers.ID_MAPPER.put(Mekanism.rl("fluid_tank"), RenderFluidTankItem.Unbaked.MAP_CODEC);
        SpecialModelRenderers.ID_MAPPER.put(Mekanism.rl("robit"), RenderRobitItem.Unbaked.MAP_CODEC);
        RobitModels.register();
        SelectItemModelProperties.ID_MAPPER.put(Mekanism.rl("crafting_formula"), CraftingFormulaStatus.TYPE);
        SelectItemModelProperties.ID_MAPPER.put(Mekanism.rl("client_radiation"), ClientRadiationScale.TYPE);
        ConditionalItemModelProperties.ID_MAPPER.put(Mekanism.rl("config_card"), ConfigCardEncoded.CODEC);
        ItemTintSources.ID_MAPPER.put(Mekanism.rl("color_component"), ColorComponent.MAP_CODEC);
        ItemTintSources.ID_MAPPER.put(Mekanism.rl("color_modulation_unit"), ColorModulationTint.MAP_CODEC);
        BlockTintSource tier = state -> Attribute.getBaseTier(state.getBlock()).getPackedColor();
        BlockColorRegistry.register(List.of(tier), MekanismBlocks.BASIC_FLUID_TANK.get(), MekanismBlocks.ADVANCED_FLUID_TANK.get(),
              MekanismBlocks.ELITE_FLUID_TANK.get(), MekanismBlocks.ULTIMATE_FLUID_TANK.get(), MekanismBlocks.CREATIVE_FLUID_TANK.get());
        BlockColorRegistry.register(List.of(QIOBlockTintSource.INSTANCE), MekanismBlocks.QIO_DRIVE_ARRAY.get(),
              MekanismBlocks.QIO_DASHBOARD.get(), MekanismBlocks.QIO_IMPORTER.get(), MekanismBlocks.QIO_EXPORTER.get(), MekanismBlocks.QIO_REDSTONE_ADAPTER.get());
        BlockColorRegistry.register(List.of(LogisticalTransporterBlockTintSource.INSTANCE), MekanismBlocks.BASIC_LOGISTICAL_TRANSPORTER.get(),
              MekanismBlocks.ADVANCED_LOGISTICAL_TRANSPORTER.get(), MekanismBlocks.ELITE_LOGISTICAL_TRANSPORTER.get(), MekanismBlocks.ULTIMATE_LOGISTICAL_TRANSPORTER.get());
        for (var resource : PrimaryResource.VALUES) {
            var info = resource.getResourceBlockInfo();
            if (info != null) BlockColorRegistry.register(List.<BlockTintSource>of(_ -> resource.getTint()), MekanismBlocks.PROCESSED_RESOURCE_BLOCKS.get(info).get());
        }
        for (var entry : MekanismFluids.FLUIDS.getEntries()) {
            var type = entry.getFluidType();
            FluidRenderingRegistry.register(entry.get(), entry.getFlowingFluid().get(), new FluidModel.Unbaked(
                  new Material(type.stillTexture), new Material(type.flowingTexture), new Material(type.overlayTexture), _ -> type.color));
        }
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_ENERGY_CUBE.get(), _ -> new RenderEnergyCube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.BASIC_FLUID_TANK.get(), _ -> new RenderFluidTank());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_ENERGY_CUBE.get(), _ -> new RenderEnergyCube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ADVANCED_FLUID_TANK.get(), _ -> new RenderFluidTank());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_ENERGY_CUBE.get(), _ -> new RenderEnergyCube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ELITE_FLUID_TANK.get(), _ -> new RenderFluidTank());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_ENERGY_CUBE.get(), _ -> new RenderEnergyCube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.ULTIMATE_FLUID_TANK.get(), _ -> new RenderFluidTank());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.CREATIVE_ENERGY_CUBE.get(), _ -> new RenderEnergyCube());
        BlockEntityRendererRegistry.register(MekanismTileEntityTypes.CREATIVE_FLUID_TANK.get(), _ -> new RenderFluidTank());
    }

    public static void collect(FoilableBlockModelRenderState render, BlockState state) {
        var model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        model.collectParts(RandomSource.create(42), render.setupModel(ModelUtil.IDENTITY, model.hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT)));
        var tier = Attribute.getBaseTier(state.getBlock());
        if (tier != null) render.tintLayers().add(tier.getPackedColor());
    }

    private record Bucket(Identifier fluid) implements ItemModel.Unbaked {
        private static final Identifier MODEL = Mekanism.rl("item/filled_bucket");
        static final MapCodec<Bucket> CODEC = Identifier.CODEC.fieldOf("fluid").xmap(Bucket::new, Bucket::fluid);

        @Override public MapCodec<Bucket> type() { return CODEC; }
        @Override public void resolveDependencies(Resolver resolver) { resolver.markDependency(MODEL); }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, org.joml.Matrix4fc transform) {
            var entry = MekanismFluids.FLUIDS.getEntries().stream().filter(e -> fluid.equals(e.getId())).findFirst().orElseThrow();
            return new CuboidItemModelWrapper.Unbaked(MODEL, Optional.empty(),
                  List.of(new Constant(-1), new Constant(entry.getFluidType().color))).bake(context, transform);
        }
    }
}
