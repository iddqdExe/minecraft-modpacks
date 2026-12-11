package owmii.powah.lib.logistics.energy;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import owmii.powah.components.PowahComponents;
import owmii.powah.lib.item.IEnergyContainingItem;
import team.reborn.energy.api.EnergyStorage;

/**
 * Энергия в предмете Powah (батареи, конденсаторы) как EnergyStorage Team Reborn Energy.
 * Запас хранится в компоненте {@link PowahComponents#ENERGY_STORED}, ёмкость берётся у предмета.
 * Перенесено с ItemAccess NeoForge на ContainerItemContext Fabric.
 */
public class EnergyItemHandler implements EnergyStorage {
    protected final ContainerItemContext context;
    protected final Item validItem;
    protected final IEnergyContainingItem.Info energyInfo;

    public EnergyItemHandler(ContainerItemContext context, IEnergyContainingItem.Info energyInfo) {
        this.context = context;
        // Запоминаем предмет: если в слоте окажется другой, энергию из него не отдаём.
        this.validItem = context.getItemVariant().getItem();
        this.energyInfo = energyInfo;
    }

    private long getCapacityPerItem() {
        return energyInfo.capacity();
    }

    protected long getAmountFrom(ItemVariant variant) {
        if (!variant.isOf(validItem)) {
            return 0;
        }
        return variant.getComponents().getOrDefault(PowahComponents.ENERGY_STORED, 0L);
    }

    protected ItemVariant update(ItemVariant variant, long newAmount) {
        return variant.withComponents(DataComponentPatch.builder().set(PowahComponents.ENERGY_STORED, newAmount).build());
    }

    @Override
    public boolean supportsInsertion() {
        return energyInfo.maxInsert() > 0;
    }

    @Override
    public boolean supportsExtraction() {
        return energyInfo.maxExtract() > 0;
    }

    @Override
    public long getAmount() {
        return context.getAmount() * getAmountFrom(context.getItemVariant());
    }

    @Override
    public long getCapacity() {
        if (!context.getItemVariant().isOf(validItem)) {
            return 0;
        }
        return context.getAmount() * getCapacityPerItem();
    }

    @Override
    public long insert(long maxAmount, TransactionContext tx) {
        StoragePreconditions.notNegative(maxAmount);

        long count = context.getAmount();
        if (count == 0) {
            return 0;
        }
        long perItem = Math.min(energyInfo.maxInsert(), maxAmount / count);
        if (perItem == 0) {
            return 0;
        }

        ItemVariant variant = context.getItemVariant();
        if (!variant.isOf(validItem)) {
            return 0;
        }
        long current = getAmountFrom(variant);
        long insertedPerItem = Math.min(perItem, getCapacityPerItem() - current);
        if (insertedPerItem > 0) {
            ItemVariant filled = update(variant, current + insertedPerItem);
            return insertedPerItem * context.exchange(filled, count, tx);
        }
        return 0;
    }

    @Override
    public long extract(long maxAmount, TransactionContext tx) {
        StoragePreconditions.notNegative(maxAmount);

        long count = context.getAmount();
        if (count == 0) {
            return 0;
        }
        long perItem = Math.min(energyInfo.maxExtract(), maxAmount / count);
        if (perItem == 0) {
            return 0;
        }

        ItemVariant variant = context.getItemVariant();
        long current = getAmountFrom(variant);
        long extractedPerItem = Math.min(perItem, current);
        if (extractedPerItem > 0) {
            ItemVariant emptied = update(variant, current - extractedPerItem);
            return extractedPerItem * context.exchange(emptied, count, tx);
        }
        return 0;
    }
}
