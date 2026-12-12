package owmii.powah.client.render.tile;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class MagmatorRendererState extends BlockEntityRenderState {
    public FluidVariant tank = FluidVariant.blank();
    public float fill;
}
