package mekanism.client.recipe_viewer.jei;

import mekanism.port.bridge.FluidBridge;
import mekanism.port.neo.fluids.FluidStack;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.fabric.ingredients.fluids.JeiFluidIngredient;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

// За границей Mekanism JEI Fabric считает жидкость в каплях. Химикаты остаются в единицах Mekanism.
final class JeiFluids {
    private JeiFluids() {}

    static IJeiFluidIngredient ingredient(FluidStack stack) {
        return new JeiFluidIngredient(FluidVariant.of(stack.getFluid(), stack.getComponentsPatch()), FluidBridge.toDroplets(stack.amount()));
    }

    static Object fromJei(Object ingredient) {
        if (ingredient instanceof IJeiFluidIngredient fluid) {
            var variant = fluid.getFluidVariant();
            return new FluidStack(variant.typeHolder(), Math.toIntExact(FluidBridge.toMb(fluid.getAmount())), variant.getComponentsPatch());
        }
        return ingredient;
    }
}
