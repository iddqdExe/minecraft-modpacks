package mekanism.common.lib.recipetransfer;

import mekanism.port.neo.transfer.ResourceHandler;
import mekanism.port.neo.transfer.ResourceHandlerUtil;
import mekanism.port.neo.transfer.item.ItemResource;
import mekanism.port.neo.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

public interface RecipePlacementHelper<RESULT extends @Nullable Object> {

    ResourceHandler<ItemResource> itemHandler();

    default boolean sendItemsToPlayerInventory(ItemResource resource, int amount, TransactionContext transaction) {
        return ResourceHandlerUtil.insertStacking(itemHandler(), resource, amount, transaction) == amount;
    }

    default RESULT successNoAction() {
        return success();
    }

    RESULT success();

    RESULT error();

    default RESULT missingItems(int slot) {
        return error();
    }

    default RESULT notEnoughRoom() {
        return error();
    }

    default RESULT unableToClearInput(int slot) {
        return error();
    }

    default void markInputUsed(int slotUsedFor, ItemResource resource, int amount) {
    }

    boolean useMaxItems();
}