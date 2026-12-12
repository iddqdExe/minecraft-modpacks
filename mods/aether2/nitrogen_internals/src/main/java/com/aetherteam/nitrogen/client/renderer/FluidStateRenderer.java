package com.aetherteam.nitrogen.client.renderer;

import com.aetherteam.nitrogen.client.renderer.state.FluidStateRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

public class FluidStateRenderer extends PictureInPictureRenderer<FluidStateRenderState> {

    public FluidStateRenderer() {
        super();
    }

    @Override
    public Class<FluidStateRenderState> getRenderStateClass() {
        return FluidStateRenderState.class;
    }

    @Override
    protected void renderToTexture(FluidStateRenderState state, PoseStack stack, SubmitNodeCollector submitNodeCollector) {
    }

    @Override
    protected String getTextureLabel() {
        return "FluidState";
    }
}
