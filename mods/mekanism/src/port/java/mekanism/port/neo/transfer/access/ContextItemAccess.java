package mekanism.port.neo.transfer.access;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import mekanism.port.bridge.ItemBridge;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.TransactionContext;

/** ItemAccess поверх контекста Fabric: игрок, курсор, слот, или контекст, который пришёл от другого мода. */
record ContextItemAccess(ContainerItemContext context) implements ItemAccess {
    @Override
    public ItemResource getResource() {
        return ItemBridge.toResource(context.getItemVariant());
    }

    @Override
    public int getAmount() {
        // При открытии бака пустой рукой Fabric не разрешает запрашивать количество.
        if (context.getItemVariant().isBlank()) return 0;
        return (int) Math.min(Integer.MAX_VALUE, context.getAmount());
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        return (int) context.insert(ItemBridge.toVariant(resource), amount, transaction);
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        return (int) context.extract(ItemBridge.toVariant(resource), amount, transaction);
    }
}
