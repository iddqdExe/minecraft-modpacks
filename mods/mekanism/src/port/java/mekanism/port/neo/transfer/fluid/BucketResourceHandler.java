package mekanism.port.neo.transfer.fluid;

import mekanism.port.neo.fluids.FluidType;
import mekanism.port.neo.transfer.ItemAccessResourceHandler;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.item.ItemResource;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/** Ведро обменивается целиком. Частичную вставку и извлечение запрещаем. */
public final class BucketResourceHandler extends ItemAccessResourceHandler<FluidResource> {
    public BucketResourceHandler(ItemAccess access) {
        super(access, 1);
    }

    @Override protected FluidResource getResourceFrom(ItemResource item, int index) {
        if (item.getItem() instanceof BucketItem bucket && bucket.getContent() != Fluids.EMPTY) {
            return FluidResource.of(bucket.getContent());
        }
        return FluidResource.EMPTY;
    }

    @Override protected int getAmountFrom(ItemResource item, int index) {
        return getResourceFrom(item, index).isEmpty() ? 0 : FluidType.BUCKET_VOLUME;
    }

    @Override protected int getCapacity(int index, FluidResource resource) {
        return FluidType.BUCKET_VOLUME;
    }

    @Override public boolean isValid(int index, FluidResource fluid) {
        return fluid.isComponentsPatchEmpty() && fluid.getFluid().getBucket() instanceof BucketItem bucket
                && bucket.getContent() == fluid.getFluid() && itemAccess.getResource().getItem() instanceof BucketItem;
    }

    @Override protected ItemResource update(ItemResource item, int index, FluidResource fluid, int amount) {
        if (amount == 0) return ItemResource.of(Items.BUCKET);
        if (amount == FluidType.BUCKET_VOLUME && item.is(Items.BUCKET)) return ItemResource.of(fluid.getFluid().getBucket());
        return ItemResource.EMPTY;
    }
}
