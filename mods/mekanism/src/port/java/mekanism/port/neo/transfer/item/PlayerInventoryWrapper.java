package mekanism.port.neo.transfer.item;

import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.minecraft.world.InteractionHand;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import mekanism.port.bridge.ItemBridge;
import mekanism.port.neo.transfer.DelegatingResourceHandler;
import mekanism.port.neo.transfer.RangedResourceHandler;
import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.transaction.TransactionContext;

/** Инвентарь игрока как хранилище предметов, как PlayerInventoryWrapper NeoForge; внутри — PlayerInventoryStorage Fabric. */
public final class PlayerInventoryWrapper extends DelegatingResourceHandler<ItemResource> {
    private final PlayerInventoryStorage storage;

    private PlayerInventoryWrapper(PlayerInventoryStorage storage) {
        super(ItemBridge.fromFabric(storage));
        this.storage = storage;
    }

    public static PlayerInventoryWrapper of(Player player) {
        return new PlayerInventoryWrapper(PlayerInventoryStorage.of(player));
    }

    public static PlayerInventoryWrapper of(Inventory inventory) {
        return new PlayerInventoryWrapper(PlayerInventoryStorage.of(inventory));
    }

    /** Основные слоты: хотбар и рюкзак (0–35). */
    public ResourceHandler<ItemResource> getMainSlots() {
        return RangedResourceHandler.of(this, 0, Inventory.INVENTORY_SIZE);
    }

    public ResourceHandler<ItemResource> getHandSlot(InteractionHand hand) {
        return ItemBridge.fromFabric(storage.getHandSlot(hand));
    }

    public ResourceHandler<ItemResource> getHandSlots() {
        return ItemBridge.fromFabric(new CombinedSlottedStorage<>(List.of(
                storage.getHandSlot(InteractionHand.MAIN_HAND), storage.getHandSlot(InteractionHand.OFF_HAND))));
    }

    public void drop(ItemResource resource, int amount, boolean random, boolean retainOwnership, TransactionContext tx) {
        storage.drop(ItemBridge.toVariant(resource), amount, random, retainOwnership, tx);
    }

    /** Кладёт предметы в инвентарь, а не влезшее бросает рядом. */
    public void placeItemBackInInventory(ItemResource resource, int amount, TransactionContext transaction) {
        storage.offerOrDrop(ItemBridge.toVariant(resource), amount, transaction);
    }
}
