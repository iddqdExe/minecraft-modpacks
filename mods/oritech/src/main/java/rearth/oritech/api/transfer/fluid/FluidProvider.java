package rearth.oritech.api.transfer.fluid;

import net.minecraft.core.Direction;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;
import org.jetbrains.annotations.Nullable;

public interface FluidProvider {

    ResourceHandler<FluidResource> getFluidLookup(@Nullable Direction direction);

    interface Item {
        int getFluidCapacity();
    }

}
