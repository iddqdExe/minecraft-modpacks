package mekanism.port.neo.fluids.crafting.display;

import mekanism.port.neo.fluids.FluidStack;

public enum FluidStackContentsFactory implements ForFluidStacks<FluidStack> {
    INSTANCE;

    @Override
    public FluidStack forStack(FluidStack stack) {
        return stack;
    }
}
