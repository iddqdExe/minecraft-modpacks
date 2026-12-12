package mekanism.client.render.tileentity;

import mekanism.common.Mekanism;
import mekanism.common.tile.TileEntityPersonalChest;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.util.CommonColors;

public class RenderPersonalChest extends ChestRenderer<TileEntityPersonalChest> {

    //nb: this is stitched by the Item's use of the texture
    private static final Identifier TEXTURE = Mekanism.rl("models/personal_chest");
    private static final SpriteId MATERIAL = Sheets.BLOCKS_MAPPER.apply(TEXTURE);

    private final ChestModel lid;
    private final SpriteGetter sprites;

    public RenderPersonalChest(BlockEntityRendererProvider.Context context) {
        super(context);
        lid = new ChestModel(context.bakeLayer(ModelLayers.CHEST));
        sprites = context.sprites();
    }

    @Override
    public void submit(ChestRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.mulPose(modelTransformation(state.facing));
        float closed = 1 - state.open;
        float angle = 1 - closed * closed * closed;
        collector.submitModel(lid, angle, pose, state.lightCoords, OverlayTexture.NO_OVERLAY, CommonColors.WHITE, MATERIAL, sprites, 0);
        if (state.breakProgress != null) {
            collector.order(1).submitCrumblingOverlay(lid, angle, pose, MATERIAL.renderType(lid.renderType()),
                  state.lightCoords, 0, CommonColors.WHITE, state.breakProgress);
        }
        pose.popPose();
    }
}
