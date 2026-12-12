package com.aetherteam.nitrogen.client.renderer;

import com.aetherteam.nitrogen.client.renderer.state.BlockStateRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class BlockStateRenderer extends PictureInPictureRenderer<BlockStateRenderState> {
    private final BlockModelRenderState blockModelRenderState = new BlockModelRenderState();

    public BlockStateRenderer() {
        super();
    }

    @Override
    public Class<BlockStateRenderState> getRenderStateClass() {
        return BlockStateRenderState.class;
    }

    @Override
    protected void renderToTexture(BlockStateRenderState state, PoseStack stack, SubmitNodeCollector submitNodeCollector) {
        stack.translate(0.425F, -0.25F, 5.0F);
        stack.rotateDegrees(Axis.XP, -30.0F);
        stack.rotateDegrees(Axis.YP, 45.0F);
        stack.scale(-0.6F, -0.6F, -0.6F);

        this.blockModelRenderState.clear();
        Minecraft.getInstance().getModelManager().getBlockModelSet().get(state.blockState()).update(this.blockModelRenderState, state.blockState(), BlockDisplayContext.create(), 0L);
        this.blockModelRenderState.submit(stack, submitNodeCollector, 15728880, OverlayTexture.NO_OVERLAY, 0);
    }

    @Override
    protected String getTextureLabel() {
        return "BlockState";
    }
}
