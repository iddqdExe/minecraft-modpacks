package rearth.oritech.item.other;

import net.minecraft.core.component.DataComponents;
import rearth.oritech.port.neo.fluids.SimpleFluidContent;
import rearth.oritech.port.neo.transfer.access.ItemAccess;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;
import rearth.oritech.port.neo.transfer.fluid.ItemAccessFluidHandler;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.init.ComponentContent;

public class PortableTankFluidHandler extends ItemAccessFluidHandler {

    public PortableTankFluidHandler(ItemAccess itemAccess, int capacity) {
        super(itemAccess, ComponentContent.STORED_FLUID.get(), capacity);
    }

    @Override
    protected ItemResource update(ItemResource accessResource, int index, FluidResource newResource, int newAmount) {
        if (newAmount == 0) {
            return accessResource
                    .without(component)
                    .with(DataComponents.MAX_STACK_SIZE, accessResource.getItem().getDefaultMaxStackSize());
        }

        return accessResource
                .with(component, SimpleFluidContent.copyOf(newResource.toStack(newAmount)))
                .with(DataComponents.MAX_STACK_SIZE, 1);
    }
}
