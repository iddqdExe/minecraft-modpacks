package rearth.oritech.port.neo.transfer.access;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import rearth.oritech.port.neo.capabilities.ItemCapability;
import rearth.oritech.port.neo.transfer.RangedResourceHandler;
import rearth.oritech.port.neo.transfer.ResourceHandler;
import rearth.oritech.port.neo.transfer.TransferPreconditions;
import rearth.oritech.port.neo.transfer.item.ItemResource;
import rearth.oritech.port.neo.transfer.transaction.Transaction;
import rearth.oritech.port.neo.transfer.transaction.TransactionContext;

/**
 * Доступ к месту, где лежит предмет (рука игрока, слот, курсор, отдельная стопка), как ItemAccess NeoForge.
 * Через него хранилища внутри предметов меняют сам предмет (компоненты) в транзакции.
 * Варианты для игрока опираются на ContainerItemContext Fabric.
 */
public interface ItemAccess {
    static ItemAccess forPlayerInteraction(Player player, InteractionHand hand) {
        return of(ContainerItemContext.forPlayerInteraction(player, hand));
    }

    static ItemAccess forInfiniteMaterials(Player player, ItemStack contents) {
        if (!player.hasInfiniteMaterials()) {
            throw new IllegalArgumentException("Player " + player + " does not have infinite materials");
        }
        return of(ContainerItemContext.forCreativeInteraction(player, contents));
    }

    static ItemAccess forPlayerCursor(Player player, AbstractContainerMenu menu) {
        return of(ContainerItemContext.ofPlayerCursor(player, menu));
    }

    static ItemAccess forPlayerSlot(Player player, int slot) {
        return of(ContainerItemContext.ofPlayerSlot(player, PlayerInventoryStorage.of(player).getSlot(slot)));
    }

    static ItemAccess forHandlerIndex(ResourceHandler<ItemResource> handler, int index) {
        return new HandlerItemAccess(handler, index);
    }

    static ItemAccess forHandlerIndexStrict(ResourceHandler<ItemResource> handler, int index) {
        return new HandlerItemAccess(RangedResourceHandler.ofSingleIndex(handler, index), 0);
    }

    /** Отдельная стопка: после коммита изменения того же предмета пишутся в эту же стопку. */
    static ItemAccess forStack(ItemStack stack) {
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("Expected stack to be non-empty.");
        }
        return new StackItemAccess(stack);
    }

    /** Доступ поверх контекста Fabric (порт): для предметов, которые запрашивают другие моды. */
    static ItemAccess of(ContainerItemContext context) {
        if (context instanceof AccessItemContext accessContext) {
            return accessContext.access();
        }
        return new ContextItemAccess(context);
    }

    default ItemAccess oneByOne() {
        return new OneByOneItemAccess(this);
    }

    @Nullable
    default <T> T getCapability(ItemCapability<T, ItemAccess> capability) {
        return capability.getCapability(getResource().toStack(Math.max(1, getAmount())), this);
    }

    ItemResource getResource();

    int getAmount();

    int insert(ItemResource resource, int amount, TransactionContext transaction);

    int extract(ItemResource resource, int amount, TransactionContext transaction);

    /** Заменяет {@code amount} текущих предметов на {@code newResource}; всё или ничего. */
    default int exchange(ItemResource newResource, int amount, @Nullable TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(newResource, amount);
        var currentResource = getResource();
        TransferPreconditions.checkNonEmpty(currentResource);
        try (var tx = Transaction.open(transaction)) {
            int extracted = extract(currentResource, amount, tx);
            if (extracted > 0 && insert(newResource, extracted, tx) == extracted) {
                tx.commit();
                return extracted;
            }
        }
        return 0;
    }
}
