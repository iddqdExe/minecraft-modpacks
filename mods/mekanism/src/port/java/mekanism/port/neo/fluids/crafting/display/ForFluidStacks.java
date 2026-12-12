package mekanism.port.neo.fluids.crafting.display;

import mekanism.port.neo.fluids.FluidStack;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;

@FunctionalInterface
public interface ForFluidStacks<T> extends DisplayContentsFactory<T> {
    T forStack(FluidStack stack);
}
