package rearth.oritech.port.neo.transfer.access;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import rearth.oritech.port.bridge.ItemBridge;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/** ItemAccess поверх контекста Fabric: игрок, курсор, слот, или контекст, который пришёл от другого мода. */
record ContextItemAccess(ContainerItemContext context) implements ItemAccess {
    @Override
    public ItemResource getResource() {
        return ItemBridge.toResource(context.getItemVariant());
    }

    @Override
    public int getAmount() {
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
