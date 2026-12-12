package rearth.oritech.client.init;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.Fluid;
import rearth.oritech.Oritech;
import rearth.oritech.client.renderers.StrangeMatterFluidRenderer;
import rearth.oritech.init.FluidContent;
import rearth.oritech.util.ColorHelper;

import java.util.function.Supplier;

public final class FluidModelContent {

    private static final Material GAS_DARK = new Material(Oritech.id("block/fluid/fluid_gas_dark"));
    private static final Material STRANGE_PALE = new Material(Oritech.id("block/fluid/fluid_strange_pale_2"));
    private static final Material STEAM = new Material(Oritech.id("block/fluid/fluid_steam"));
    private static final Material MOLTEN = new Material(Oritech.id("block/fluid/fluid_molten"));
    private static final Material MOLTEN_METAL = new Material(Oritech.id("block/fluid/molten_metal"));
    private static final Material ROILING_PLASMA = new Material(Oritech.id("block/fluid/fluid_roiling_plasma"));
    private static final Material STRANGE_MIXTURE = new Material(Oritech.id("block/fluid/fluid_strange_mixture"), true);

    private FluidModelContent() {
    }

    // Порт: было registerFluidModels(RegisterFluidModelsEvent) NeoForge; теперь модели жидкостей
    // регистрируются в FluidRenderingRegistry Fabric, вызов — из инициализации клиента.
    // FluidTintSources.constant NeoForge → ванильный BlockTintSources.constant (тот же цвет в мире и в руке).
    public static void register() {
        register(constant(GAS_DARK, ColorHelper.argb(0.478f, 0.478f, 0.478f)), FluidContent.STILL_OIL, FluidContent.FLOWING_OIL);
        register(constant(STRANGE_PALE, ColorHelper.argb(0.176f, 0.239f, 0.282f)), FluidContent.STILL_FUEL, FluidContent.FLOWING_FUEL);
        register(constant(STRANGE_PALE, ColorHelper.argb(0.25f, 0.316f, 0.086f)), FluidContent.STILL_BIOFUEL, FluidContent.FLOWING_BIOFUEL);
        register(constant(STEAM, ColorHelper.WHITE), FluidContent.STILL_STEAM, FluidContent.FLOWING_STEAM);
        register(constant(MOLTEN, ColorHelper.argb(0.135f, 0.135f, 0.135f)), FluidContent.STILL_HEAVY_OIL, FluidContent.FLOWING_HEAVY_OIL);
        register(constant(STEAM, ColorHelper.argb(0.735f, 0.735f, 0.235f)), FluidContent.STILL_DIESEL, FluidContent.FLOWING_DIESEL);
        register(constant(MOLTEN, ColorHelper.argb(0.949f, 0.929f, 0.745f)), FluidContent.STILL_NAPHTHA, FluidContent.FLOWING_NAPHTHA);
        register(constant(STEAM, ColorHelper.argb(0.398f, 1f, 0.3f)), FluidContent.STILL_SULFURIC_ACID, FluidContent.FLOWING_SULFURIC_ACID);
        register(constant(STEAM, ColorHelper.argb(0.7f, 1f, 0.7f)), FluidContent.STILL_SILICON_WASH, FluidContent.FLOWING_SILICON_WASH);
        register(constant(MOLTEN_METAL, ColorHelper.argb(0.627f, 0.849f, 1f)), FluidContent.STILL_MINERAL_SLURRY, FluidContent.FLOWING_MINERAL_SLURRY);
        register(constant(ROILING_PLASMA, ColorHelper.argb(1f, 0.7f, 0.7f)), FluidContent.STILL_SHEOL_FIRE, FluidContent.FLOWING_SHEOL_FIRE);
        // Порт: собственный рендерер жидкости NeoForge передавался 5-м аргументом FluidModel.Unbaked;
        // в Fabric это FluidRenderHandler, который регистрируется вместе с моделью.
        register(constant(STRANGE_MIXTURE, ColorHelper.argb(1f, 1f, 1f)), StrangeMatterFluidRenderer.INSTANCE,
            FluidContent.STILL_STRANGE_MATTER, FluidContent.FLOWING_STRANGE_MATTER);
    }

    private static FluidModel.Unbaked constant(Material material, int color) {
        return new FluidModel.Unbaked(material, material, null, BlockTintSources.constant(color));
    }

    private static void register(FluidModel.Unbaked model, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
        FluidRenderingRegistry.register(still.get(), flowing.get(), model);
    }

    private static void register(FluidModel.Unbaked model, FluidRenderHandler handler,
                                 Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
        FluidRenderingRegistry.register(still.get(), flowing.get(), model, handler);
    }
}
