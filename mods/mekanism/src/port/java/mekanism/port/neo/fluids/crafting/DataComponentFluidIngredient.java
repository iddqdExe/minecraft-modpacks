package mekanism.port.neo.fluids.crafting;

import mekanism.port.neo.fluids.FluidStack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.world.level.material.Fluid;

public record DataComponentFluidIngredient(HolderSet<Fluid> fluidSet, DataComponentExactPredicate components,
                                           boolean strict) implements FluidIngredient {
    public static FluidIngredient of(boolean strict, DataComponentExactPredicate components, Holder<Fluid> fluid) {
        return new DataComponentFluidIngredient(HolderSet.direct(fluid), components, strict);
    }

    public boolean isStrict() { return strict; }

    @Override
    public boolean test(FluidStack stack) {
        return FluidIngredient.super.test(stack) && (strict
                ? DataComponentExactPredicate.allOf(stack.getComponents()).equals(components) : components.test(stack));
    }
}
