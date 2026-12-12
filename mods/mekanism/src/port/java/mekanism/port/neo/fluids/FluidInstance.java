package mekanism.port.neo.fluids;

import net.minecraft.core.TypedInstance;
import net.minecraft.world.level.material.Fluid;

public interface FluidInstance extends TypedInstance<Fluid> {
    default Fluid getFluid() {
        return typeHolder().value();
    }

    default FluidType getFluidType() {
        return FluidType.of(getFluid());
    }
}
