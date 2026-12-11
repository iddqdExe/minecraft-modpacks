package owmii.powah.client;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.FluidState;

public final class ClientUtils {
    private ClientUtils() {
    }

    public static TextureAtlasSprite getStillTexture(FluidVariant fluid) {
        FluidState fluidState = fluid.getFluid().defaultFluidState();
        FluidModel fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
        return fluidModel.stillMaterial().sprite();
    }

    /** В NeoForge — FluidTintSource модели жидкости; в Fabric — обработчик рендера жидкости. */
    public static int getFluidColor(FluidVariant fluid) {
        return FluidVariantRendering.getColor(fluid);
    }
}
