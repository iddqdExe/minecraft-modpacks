package rearth.oritech.port.bridge;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;

/** Мост жидкостей: ResourceHandler&lt;FluidResource&gt; в mB ↔ Storage&lt;FluidVariant&gt; в каплях. */
public final class FluidBridge {
    /** Капель Fabric в 1 mB. */
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    static final ResourceConverter<FluidResource, FluidVariant> CONVERTER = new ResourceConverter<>() {
        @Override
        public FluidVariant toVariant(FluidResource resource) {
            return FluidBridge.toVariant(resource);
        }

        @Override
        public FluidResource toResource(FluidVariant variant) {
            return FluidBridge.toResource(variant);
        }

        @Override
        public FluidResource emptyResource() {
            return FluidResource.EMPTY;
        }

        @Override
        public long scale() {
            return DROPLETS_PER_MB;
        }
    };

    private FluidBridge() {
    }

    public static FluidVariant toVariant(FluidResource resource) {
        return resource.isEmpty() ? FluidVariant.blank() : FluidVariant.of(resource.getFluid(), resource.getComponentsPatch());
    }

    public static FluidResource toResource(FluidVariant variant) {
        return variant.isBlank() ? FluidResource.EMPTY : FluidResource.of(variant.typeHolder(), variant.getComponentsPatch());
    }

    public static long toDroplets(long mb) {
        return mb * DROPLETS_PER_MB;
    }

    /** Капли в mB с округлением вниз. */
    public static long toMb(long droplets) {
        return droplets / DROPLETS_PER_MB;
    }

    @SuppressWarnings("unchecked")
    public static SlottedStorage<FluidVariant> toFabric(ResourceHandler<FluidResource> handler) {
        if (handler instanceof StorageHandler<?, ?> wrapper && wrapper.storage instanceof SlottedStorage<?> slotted) {
            return (SlottedStorage<FluidVariant>) slotted;
        }
        return new HandlerStorage<>(handler, CONVERTER);
    }

    @SuppressWarnings("unchecked")
    public static ResourceHandler<FluidResource> fromFabric(Storage<FluidVariant> storage) {
        if (storage instanceof HandlerStorage<?, ?> wrapper) {
            return (ResourceHandler<FluidResource>) wrapper.handler;
        }
        return new StorageHandler<>(storage, CONVERTER);
    }
}
