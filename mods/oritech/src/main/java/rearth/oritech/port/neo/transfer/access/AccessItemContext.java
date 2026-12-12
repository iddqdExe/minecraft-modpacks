package rearth.oritech.port.neo.transfer.access;

import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import rearth.oritech.port.bridge.ItemBridge;

/**
 * Контекст Fabric поверх ItemAccess: чтобы искать хранилища предмета через поиск API Fabric
 * (своих и чужих модов). Главный слот — сам доступ, переполнение тоже уходит в доступ.
 */
public record AccessItemContext(ItemAccess access) implements ContainerItemContext {
    public static ContainerItemContext of(ItemAccess access) {
        if (access instanceof ContextItemAccess contextAccess) {
            return contextAccess.context();
        }
        return new AccessItemContext(access);
    }

    @Override
    public SingleSlotStorage<ItemVariant> getMainSlot() {
        return new SingleSlotStorage<>() {
            @Override
            public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                var current = access.getResource();
                if (resource.isBlank() || !current.isEmpty() && access.getAmount() > 0 && !ItemBridge.toVariant(current).equals(resource)) {
                    return 0;
                }
                return access.insert(ItemBridge.toResource(resource), clamp(maxAmount), rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction));
            }

            @Override
            public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                if (resource.isBlank()) {
                    return 0;
                }
                return access.extract(ItemBridge.toResource(resource), clamp(maxAmount), rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction));
            }

            @Override
            public boolean isResourceBlank() {
                return access.getResource().isEmpty() || access.getAmount() == 0;
            }

            @Override
            public ItemVariant getResource() {
                return isResourceBlank() ? ItemVariant.blank() : ItemBridge.toVariant(access.getResource());
            }

            @Override
            public long getAmount() {
                return isResourceBlank() ? 0 : access.getAmount();
            }

            @Override
            public long getCapacity() {
                return isResourceBlank() ? 64 : access.getResource().getMaxStackSize();
            }
        };
    }

    @Override
    public long insertOverflow(ItemVariant itemVariant, long maxAmount, TransactionContext transaction) {
        if (itemVariant.isBlank()) {
            return 0;
        }
        return access.insert(ItemBridge.toResource(itemVariant), clamp(maxAmount), rearth.oritech.port.neo.transfer.transaction.TransactionContext.of(transaction));
    }

    @Override
    public List<SingleSlotStorage<ItemVariant>> getAdditionalSlots() {
        return List.of();
    }

    private static int clamp(long amount) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, amount));
    }
}
