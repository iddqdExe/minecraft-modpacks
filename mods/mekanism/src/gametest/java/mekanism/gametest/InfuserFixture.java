package mekanism.gametest;

import mekanism.Mekanism;
import mekanism.machine.InfuserBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import team.reborn.energy.api.EnergyStorage;

/** Обычная машина без улучшений. Числа взяты из 10.8.0, а не из проверяемой реализации. */
final class InfuserFixture {
    static final BlockPos POS = new BlockPos(2, 1, 1);
    static final int EXTRA = 0;
    static final int INPUT = 1;
    static final int OUTPUT = 2;
    static final int POWER = 3;
    static final long CAPACITY = 1_000L;
    static final long COST_PER_TICK = 5L;

    private InfuserFixture() {}

    static InfuserBlockEntity place(GameTestHelper test) {
        test.setBlock(POS, Mekanism.INFUSER);
        return machine(test);
    }

    static InfuserBlockEntity machine(GameTestHelper test) {
        return test.getBlockEntity(POS, InfuserBlockEntity.class);
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Mekanism.id(name)).orElseThrow();
    }

    static Storage<ItemVariant> items(GameTestHelper test, Direction side) {
        var storage = ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(POS), side);
        test.assertTrue(storage != null, "Нет ItemStorage на стороне " + side);
        return storage;
    }

    static EnergyStorage power(GameTestHelper test) {
        var storage = EnergyStorage.SIDED.find(test.getLevel(), test.absolutePos(POS), Direction.UP);
        test.assertTrue(storage != null, "Сверху нет приёмника энергии");
        return storage;
    }

    static void charge(GameTestHelper test, long amount) {
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(amount, power(test).insert(amount, tx), "Приём энергии");
            tx.commit();
        }
    }

    static void insert(GameTestHelper test, Direction side, Item item, long count) {
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(count, items(test, side).insert(ItemVariant.of(item), count, tx),
                    "Вставка " + item + " со стороны " + side);
            tx.commit();
        }
    }

    static void prepareAlloy(GameTestHelper test) {
        insert(test, Direction.DOWN, Items.REDSTONE, 1);
        insert(test, Direction.UP, Items.COPPER_INGOT, 1);
    }

    static void checkOutput(GameTestHelper test, String id) {
        var be = machine(test);
        test.assertTrue(ItemStack.matches(new ItemStack(item(id)), be.getItem(OUTPUT)), "Ожидается один " + id);
        test.assertTrue(be.getItem(INPUT).isEmpty() && be.getItem(EXTRA).isEmpty(), "После операции остались ингредиенты");
        test.assertValueEqual(0, be.chemicalAmount(), "После операции остался химикат");
        test.assertValueEqual(0, be.progress(), "Прогресс после операции");
    }
}
