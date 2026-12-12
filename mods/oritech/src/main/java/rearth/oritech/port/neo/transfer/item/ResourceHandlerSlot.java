package rearth.oritech.port.neo.transfer.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import rearth.oritech.port.neo.transfer.IndexModifier;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.transaction.Transaction;
import rearth.oritech.port.neo.world.inventory.StackCopySlot;

/** Слот меню над индексом хранилища предметов, как ResourceHandlerSlot NeoForge. */
public class ResourceHandlerSlot extends StackCopySlot {
    private final ResourceHandler<ItemResource> handler;
    private final IndexModifier<ItemResource> slotModifier;

    public ResourceHandlerSlot(ResourceHandler<ItemResource> handler, IndexModifier<ItemResource> slotModifier, int handlerSlot, int x, int y) {
        super(handlerSlot, x, y);
        this.handler = handler;
        this.slotModifier = slotModifier;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && handler.isValid(getContainerSlot(), ItemResource.of(stack));
    }

    @Override
    protected ItemStack getStackCopy() {
        return handler.getResource(getContainerSlot()).toStack(handler.getAmountAsInt(getContainerSlot()));
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        slotModifier.set(getContainerSlot(), ItemResource.of(stack), stack.getCount());
    }

    @Override
    public void onQuickCraft(ItemStack oldStack, ItemStack newStack) {
    }

    @Override
    public int getMaxStackSize() {
        return handler.getCapacityAsInt(getContainerSlot(), ItemResource.EMPTY);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return handler.getCapacityAsInt(getContainerSlot(), ItemResource.of(stack));
    }

    @Override
    public boolean mayPickup(Player player) {
        var resource = handler.getResource(getContainerSlot());
        if (resource.isEmpty()) {
            return false;
        }
        try (var tx = Transaction.openRoot()) {
            return handler.extract(getContainerSlot(), resource, 1, tx) == 1;
        }
    }

    public ResourceHandler<ItemResource> getResourceHandler() {
        return handler;
    }

    // NeoForge добавлял этот метод в Slot; в ванили его нет — оставлен для кода, который его вызывает
    public boolean isSameInventory(Slot other) {
        return other instanceof ResourceHandlerSlot slot && slot.handler == handler;
    }
}
