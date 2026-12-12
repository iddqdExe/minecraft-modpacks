package rearth.oritech.util;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.FlowingFluid;
import rearth.oritech.port.neo.fluids.FluidStack;

public final class ColorHelper {

    public static int argb(float r, float g, float b) {
        return argb(r, g, b, 1f);
    }

    public static int argb(float r, float g, float b, float a) {
        return ((int) (a * 255) << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static int makeOpaque(int argbColor) {
        return argbColor | 0xFF000000;
    }

    /**
     * Resolves the tint color (ARGB) of the given fluid using the data-driven fluid models introduced in NeoForge 26.1.
     * This replaces the removed {@code IClientFluidTypeExtensions#getTintColor}. Client-side only.
     *
     * @return the fluid's ARGB tint color, or {@link #WHITE} if the fluid has no tint source.
     */
    public static int getFluidTint(FluidStack stack) {
        // Порт: FluidTintSource#colorAsStack NeoForge → FluidVariantRendering.getColor Fabric. Он берёт оттенок
        // из той же модели жидкости (BlockTintSource#color вне мира), а для воды вне мира даёт цвет по умолчанию.
        // FluidVariant принимает только источник, поэтому текущую жидкость сводим к её источнику.
        var fluid = stack.getFluid();
        if (fluid instanceof FlowingFluid flowing) fluid = flowing.getSource();
        return FluidVariantRendering.getColor(FluidVariant.of(fluid, stack.getComponentsPatch()));
    }

    public static final int WHITE = 0xFFFFFFFF;

    private ColorHelper() {
    }
}
