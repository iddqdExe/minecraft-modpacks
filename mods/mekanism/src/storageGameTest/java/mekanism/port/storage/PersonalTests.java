package mekanism.port.storage;

import java.util.UUID;
import mekanism.api.security.SecurityMode;
import mekanism.common.inventory.container.item.PersonalStorageItemContainer;
import mekanism.common.lib.inventory.personalstorage.PersonalStorageManager;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.TileEntityPersonalStorage;
import mekanism.port.bridge.ItemBridge;
import mekanism.port.neo.transfer.access.ItemAccess;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static mekanism.port.storage.DriveTests.POS;
import static mekanism.port.storage.DriveTests.Samples.*;

public class PersonalTests {
    static ItemStack chest(UUID owner) {
        var stack = new ItemStack(MekanismBlocks.PERSONAL_CHEST.value());
        stack.set(MekanismDataComponents.OWNER.get(), owner);
        stack.set(MekanismDataComponents.SECURITY.get(), SecurityMode.PRIVATE);
        var inventory = PersonalStorageManager.getInventoryFor(ItemAccess.forStack(stack), null);
        inventory.getContainers().get(53).setContents(A, 27, null);
        return stack;
    }

    static void checkChest(GameTestHelper test, ItemStack stack) {
        var inventory = PersonalStorageManager.getInventoryIfPresent(ItemAccess.forStack(stack), null);
        test.assertTrue(inventory != null && inventory.getContainers().size() == 54, "Личные ячейки");
        var slot = inventory.getContainers().getLast();
        test.assertValueEqual(slot.amountAsLong(), 27L, "Последняя ячейка");
        test.assertValueEqual(slot.resource(), A, "Компоненты в сундуке");
        test.assertTrue(inventory.getContainers().stream().limit(53).allMatch(s -> s.isEmpty()), "Лишние стопки");
    }

    @GameTest
    public void abortPersonalRemoval(GameTestHelper test) {
        var stack = chest(UUID.randomUUID());
        var access = ItemAccess.forStack(stack);
        var id = stack.get(MekanismDataComponents.PERSONAL_STORAGE_ID.get());
        try (var outer = Transaction.openRoot()) {
            try (var child = Transaction.open(outer)) {
                PersonalStorageManager.deleteInventory(access, child);
                test.assertFalse(access.getResource().has(MekanismDataComponents.PERSONAL_STORAGE_ID.get()), "UUID не снят");
                child.commit();
            }
        }
        test.assertValueEqual(stack.get(MekanismDataComponents.PERSONAL_STORAGE_ID.get()), id, "UUID при откате");
        checkChest(test, stack);
        try (var tx = Transaction.openRoot()) {
            PersonalStorageManager.deleteInventory(access, tx);
            tx.commit();
        }
        test.assertFalse(stack.has(MekanismDataComponents.PERSONAL_STORAGE_ID.get()), "UUID после подтверждения");
        var old = PersonalStorageManager.getInventoryForUnchecked(id, stack.get(MekanismDataComponents.OWNER.get()));
        test.assertTrue(old.getContainers().getLast().isEmpty(), "Доступен дубликат после удаления");
        test.succeed();
    }

    @GameTest
    public void personalOwnerAndReplacement(GameTestHelper test) {
        var owner = test.makeMockServerPlayerInLevel();
        var visitor = test.makeMockServerPlayerInLevel();
        try {
            test.assertFalse(owner.getUUID().equals(visitor.getUUID()), "Совпали игроки");
            var stack = chest(owner.getUUID());
            var hand = InteractionHand.MAIN_HAND;
            var item = stack.getItem();
            visitor.setItemInHand(hand, stack);
            item.use(test.getLevel(), visitor, hand);
            test.assertTrue(visitor.containerMenu == visitor.inventoryMenu, "Посетитель открыл чужой сундук");
            visitor.setItemInHand(hand, ItemStack.EMPTY);
            owner.setItemInHand(hand, stack);
            item.use(test.getLevel(), owner, hand);
            var menu = owner.containerMenu;
            test.assertTrue(menu instanceof PersonalStorageItemContainer && menu.stillValid(owner), "Не открылся личный сундук");
            test.assertTrue(ItemStack.matches(menu.getSlot(53).getItem(), A.toStack(27)), "Содержимое открытого сундука");
            owner.setItemInHand(hand, chest(owner.getUUID()));
            test.assertFalse(menu.stillValid(owner), "Старые ячейки доступны с другим сундуком");
            owner.closeContainer();
            owner.setItemInHand(hand, stack);
            item.use(test.getLevel(), owner, hand);
            test.assertTrue(owner.containerMenu instanceof PersonalStorageItemContainer &&
                    ItemStack.matches(owner.containerMenu.getSlot(53).getItem(), A.toStack(27)), "Повторное открытие");
        } finally {
            for (var player : java.util.List.of(owner, visitor)) {
                player.closeContainer();
                test.getLevel().getServer().getPlayerList().remove(player);
            }
        }
        test.succeed();
    }

    @GameTest
    public void personalBlockLoot(GameTestHelper test) {
        var world = test.getLevel();
        var pos = test.absolutePos(POS);
        var stack = chest(UUID.randomUUID());
        var block = MekanismBlocks.PERSONAL_CHEST.value();
        test.setBlock(POS, block);
        var tile = test.getBlockEntity(POS, TileEntityPersonalStorage.class);
        tile.applyComponentsFromItemStack(stack);
        block.setPlacedBy(world, pos, tile.getBlockState(), null, stack);
        test.assertFalse(stack.has(MekanismDataComponents.PERSONAL_STORAGE_ID.get()), "Остался UUID после установки");
        var port = ItemStorage.SIDED.find(world, pos, Direction.DOWN);
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(port.extract(ItemBridge.toVariant(A), 27, tx), 0L, "Автоматика извлекла из закрытого сундука");
            test.assertValueEqual(port.insert(ItemBridge.toVariant(B), 1, tx), 0L, "Автоматика вставила в закрытый сундук");
        }
        tile.getSecurity().setMode(SecurityMode.PUBLIC);
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(port.extract(ItemBridge.toVariant(A), 27, tx), 27L, "Нет доступа к открытому сундуку");
        }
        var loot = Block.getDrops(tile.getBlockState(), world, pos, tile);
        test.setBlock(POS, Blocks.AIR);
        test.assertValueEqual(loot.size(), 1, "Добыча сундука");
        checkChest(test, loot.getFirst());
        test.succeed();
    }
}
