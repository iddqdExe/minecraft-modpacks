package mekanism.port.bridge;

import mekanism.api.chemical.ChemicalResource;
import mekanism.port.neo.transfer.ResourceHandler;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import org.jspecify.annotations.Nullable;

/** Химикаты остаются ресурсами оригинального API Mekanism. Единицы хранилища и бака совпадают. */
public final class ChemicalBridge {
    private ChemicalBridge() {}

    private static final ResourceConverter<ChemicalResource, ChemicalResource> CONVERTER = new ResourceConverter<>() {
        @Override public ChemicalResource toVariant(ChemicalResource resource) { return resource; }
        @Override public ChemicalResource toResource(ChemicalResource variant) { return variant; }
        @Override public ChemicalResource emptyResource() { return ChemicalResource.EMPTY; }
        @Override public long scale() { return 1; }
    };

    public static @Nullable SlottedStorage<ChemicalResource> toFabric(@Nullable ResourceHandler<ChemicalResource> handler) {
        return handler == null ? null : new HandlerStorage<>(handler, CONVERTER);
    }
}
