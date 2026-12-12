package com.aetherteam.aetherii.client.renderer.entity.layers;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.client.renderer.entity.model.SheepuffModel;
import com.aetherteam.aetherii.client.renderer.entity.state.SheepuffRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class SheepuffWoolLayer extends RenderLayer<SheepuffRenderState, SheepuffModel<SheepuffRenderState>> {
    private static final Identifier SHEEPUFF_WOOL_TEXTURE = Identifier.fromNamespaceAndPath(AetherII.MODID, "textures/entity/mobs/sheepuff/sheepuff_wool.png");

    public SheepuffWoolLayer(RenderLayerParent<SheepuffRenderState, SheepuffModel<SheepuffRenderState>> entityRenderer) {
        super(entityRenderer);
    }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector nodes, int light, SheepuffRenderState state, float yaw, float pitch) {
        if (state.isSheared) return;
        var model = getParentModel();
        if (!state.isInvisible) {
            renderColoredCutoutModel(model, SHEEPUFF_WOOL_TEXTURE, poses, nodes, light, state, state.woolColor, 1);
        } else if (state.appearsGlowing()) {
            var outline = RenderTypes.outline(SHEEPUFF_WOOL_TEXTURE);
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            nodes.submitModel(model, state, poses, outline, light, overlay, ARGB.opaque(0));
        }
    }
}
