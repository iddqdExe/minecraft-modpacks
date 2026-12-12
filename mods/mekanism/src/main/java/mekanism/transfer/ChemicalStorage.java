package mekanism.transfer;

import mekanism.Mekanism;
import mekanism.api.chemical.ChemicalResource;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.lookup.v1.entity.EntityApiLookup;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Direction;

/** Химия хранится в единицах Mekanism, независимо от объёма обычных жидкостей Fabric. */
public final class ChemicalStorage {
    private ChemicalStorage() {}

    public static final BlockApiLookup<Storage<ChemicalResource>, Direction> SIDED =
            BlockApiLookup.get(Mekanism.id("chemical_handler"), Storage.asClass(), Direction.class);
    public static final ItemApiLookup<Storage<ChemicalResource>, ContainerItemContext> ITEM =
            ItemApiLookup.get(Mekanism.id("chemical_handler"), Storage.asClass(), ContainerItemContext.class);
    public static final EntityApiLookup<Storage<ChemicalResource>, Void> ENTITY =
            EntityApiLookup.get(Mekanism.id("chemical_handler"), Storage.asClass(), Void.class);
}
