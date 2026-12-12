package com.aetherteam.aetherii.client.renderer.blockentity;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.block.utility.SkyrootBedBlock;
import com.aetherteam.aetherii.blockentity.AetherIIBlockEntityTypes;
import com.aetherteam.aetherii.blockentity.SkyrootBedBlockEntity;
import com.aetherteam.aetherii.client.renderer.AetherIIModelLayers;
import com.aetherteam.aetherii.client.renderer.blockentity.state.SkyrootBedRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SkyrootBedBlockEntityRenderer implements BlockEntityRenderer<SkyrootBedBlockEntity, SkyrootBedRenderState> {
    private static final Identifier UNDYED = Identifier.fromNamespaceAndPath(AetherII.MODID, "textures/entity/bed/skyroot/undyed.png");
    private final Model<Unit> head;
    private final Model<Unit> foot;

    public SkyrootBedBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        head = new Model.Simple(context.bakeLayer(AetherIIModelLayers.SKYROOT_BED_HEAD), RenderTypes::entityCutout);
        foot = new Model.Simple(context.bakeLayer(AetherIIModelLayers.SKYROOT_BED_FOOT), RenderTypes::entityCutout);
    }

    @Override
    public SkyrootBedRenderState createRenderState() {
        return new SkyrootBedRenderState();
    }

    @Override
    public void extractRenderState(SkyrootBedBlockEntity bed, SkyrootBedRenderState state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(bed, state, partialTick, camera, cracks);
        var block = bed.getBlockState();
        state.bedPart = block.getValue(SkyrootBedBlock.PART);
        state.angle = block.getValue(SkyrootBedBlock.FACING);
        state.bedTexture = block.is(AetherIIBlocks.SKYROOT_BED)
                ? UNDYED : SkyrootBedRenderer.DYED_BED_TEXTURES[bed.getColor().getId()];

        var level = bed.getLevel();
        if (level != null) {
            var pair = DoubleBlockCombiner.combineWithNeigbour(AetherIIBlockEntityTypes.SKYROOT_BED,
                    SkyrootBedBlock::getBlockType, SkyrootBedBlock::getConnectedDirection, SkyrootBedBlock.FACING,
                    block, level, bed.getBlockPos(), (world, pos) -> false);
            state.lightCoords = pair.apply(new BrightnessCombiner<>()).get(state.lightCoords);
        }
    }

    @Override
    public void submit(SkyrootBedRenderState state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        var model = state.bedPart == BedPart.HEAD ? head : foot;
        var material = RenderTypes.entityCutout(state.bedTexture);
        poses.pushPose();
        // Каждая половина уже привязана к собственному блоку. Поворачиваем вокруг его центра.
        poses.translate(0.5F, 9.0F / 16.0F, 0.5F);
        poses.rotateDegrees(Axis.YN, state.angle.toYRot());
        poses.translate(0.5F, 0.0F, -1.0F);
        poses.rotateDegrees(Axis.XP, 90.0F);
        nodes.submitModel(model, Unit.INSTANCE, poses, material, state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0);
        if (state.breakProgress != null) {
            nodes.order(1).submitCrumblingOverlay(model, Unit.INSTANCE, poses, material,
                    state.lightCoords, OverlayTexture.NO_OVERLAY, -1, state.breakProgress);
        }
        poses.popPose();
    }
}
