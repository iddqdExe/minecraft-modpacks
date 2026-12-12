package rearth.oritech.port.bridge;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.item.ItemResource;

/** Мост предметов: ResourceHandler&lt;ItemResource&gt; ↔ Storage&lt;ItemVariant&gt;. */
public final class ItemBridge {
    static final ResourceConverter<ItemResource, ItemVariant> CONVERTER = new ResourceConverter<>() {
        @Override
        public ItemVariant toVariant(ItemResource resource) {
            return ItemBridge.toVariant(resource);
        }

        @Override
        public ItemResource toResource(ItemVariant variant) {
            return ItemBridge.toResource(variant);
        }

        @Override
        public ItemResource emptyResource() {
            return ItemResource.EMPTY;
        }

        @Override
        public long scale() {
            return 1;
        }
    };

    private ItemBridge() {
    }

    public static ItemVariant toVariant(ItemResource resource) {
        return resource.isEmpty() ? ItemVariant.blank() : ItemVariant.of(resource.getItem(), resource.getComponentsPatch());
    }

    public static ItemResource toResource(ItemVariant variant) {
        return variant.isBlank() ? ItemResource.EMPTY : ItemResource.of(variant.typeHolder(), variant.getComponentsPatch());
    }

    @SuppressWarnings("unchecked")
    public static SlottedStorage<ItemVariant> toFabric(ResourceHandler<ItemResource> handler) {
        if (handler instanceof StorageHandler<?, ?> wrapper && wrapper.storage instanceof SlottedStorage<?> slotted) {
            return (SlottedStorage<ItemVariant>) slotted;
        }
        return new HandlerStorage<>(handler, CONVERTER);
    }

    @SuppressWarnings("unchecked")
    public static ResourceHandler<ItemResource> fromFabric(Storage<ItemVariant> storage) {
        if (storage instanceof HandlerStorage<?, ?> wrapper) {
            return (ResourceHandler<ItemResource>) wrapper.handler;
        }
        return new StorageHandler<>(storage, CONVERTER);
    }
}
