package rearth.oritech.port.neo.transfer.item;

import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import rearth.oritech.port.bridge.ItemBridge;
import rearth.oritech.port.neo.transfer.DelegatingResourceHandler;
import rearth.oritech.port.neo.transfer.RangedResourceHandler;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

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

    /** Кладёт предметы в инвентарь, а не влезшее бросает рядом. */
    public void placeItemBackInInventory(ItemResource resource, int amount, TransactionContext transaction) {
        storage.offerOrDrop(ItemBridge.toVariant(resource), amount, transaction);
    }
}
