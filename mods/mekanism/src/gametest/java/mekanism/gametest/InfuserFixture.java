package mekanism.gametest;

import mekanism.api.AutomationType;
import mekanism.api.MekanismRegistries;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import mekanism.port.bridge.ChemicalBridge;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import team.reborn.energy.api.EnergyStorage;

/** Обычная машина без улучшений. Числа взяты из 10.8.0, а не из проверяемой реализации. */
final class InfuserFixture {
    static final BlockPos POS = new BlockPos(2, 1, 1);
    static final Block INFUSER = MekanismBlocks.METALLURGIC_INFUSER.value();
    static final int EXTRA = 0;
    static final int INPUT = 1;
    static final int OUTPUT = 2;
    static final int POWER = 3;
    static final long CAPACITY = 1_000L;
    static final long COST_PER_TICK = 5L;

    private InfuserFixture() {}

    static TileEntityMetallurgicInfuser place(GameTestHelper test) {
        return place(test, Direction.NORTH);
    }

    static TileEntityMetallurgicInfuser place(GameTestHelper test, Direction direction) {
        return place(test, direction, new ItemStack(INFUSER));
    }

    static TileEntityMetallurgicInfuser place(GameTestHelper test, ItemStack stack) {
        return place(test, Direction.NORTH, stack);
    }

    private static TileEntityMetallurgicInfuser place(GameTestHelper test, Direction direction, ItemStack stack) {
        test.assertTrue(stack.is(INFUSER.asItem()), "Ожидается предмет металлургического инфузора");
        test.setBlock(POS, INFUSER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, direction));
        var tile = machine(test);
        // setBlock не вызывает BlockItem.place. Начальная схема сторон хранится на предмете.
        tile.applyComponentsFromItemStack(stack);
        return tile;
    }

    static TileEntityMetallurgicInfuser machine(GameTestHelper test) {
        return test.getBlockEntity(POS, TileEntityMetallurgicInfuser.class);
    }

    static ItemStack getItem(TileEntityMetallurgicInfuser tile, int slot) {
        return tile.getInventorySlots().get(slot).asItemStack();
    }

    static void setItem(TileEntityMetallurgicInfuser tile, int slot, ItemStack stack) {
        tile.getInventorySlots().get(slot).setContents(ItemResource.of(stack), stack.getCount(), null);
    }

    static ItemStack removeItem(TileEntityMetallurgicInfuser tile, int slot, int count) {
        var input = tile.getInventorySlots().get(slot);
        var resource = input.resource();
        try (var tx = mekanism.port.neo.transfer.transaction.Transaction.openRoot()) {
            int extracted = input.extract(resource, count, tx, AutomationType.MANUAL);
            tx.commit();
            return resource.toStack(extracted);
        }
    }

    static long energy(TileEntityMetallurgicInfuser tile) {
        return tile.getEnergyContainer().getAmountAsLong();
    }

    static int progress(TileEntityMetallurgicInfuser tile) {
        return tile.getRecipeProgress();
    }

    static int chemicalAmount(TileEntityMetallurgicInfuser tile) {
        return tile.infusionTank.amountAsInt();
    }

    static DataType side(TileEntityMetallurgicInfuser tile, TransmissionType type, RelativeSide side) {
        return tile.getConfig().getConfig(type).getDataType(side);
    }

    static void setSide(TileEntityMetallurgicInfuser tile, TransmissionType type, RelativeSide side, DataType mode) {
        var config = tile.getConfig().getConfig(type);
        if (!config.supports(mode)) throw new IllegalArgumentException("Недоступная настройка " + type + "/" + mode);
        if (config.setDataType(mode, side)) tile.getConfig().sideChanged(type, side);
    }

    static boolean ejecting(TileEntityMetallurgicInfuser tile) {
        return tile.getConfig().getConfig(TransmissionType.ITEM).isEjecting();
    }

    static void setEjecting(TileEntityMetallurgicInfuser tile, boolean enabled) {
        tile.getConfig().getConfig(TransmissionType.ITEM).setEjecting(enabled);
    }

    static RedstoneControl control(TileEntityMetallurgicInfuser tile) {
        return tile.getControlType();
    }

    static void setControl(TileEntityMetallurgicInfuser tile, RedstoneControl control) {
        tile.setControlType(control);
    }

    static Identifier id(String path) {
        return Mekanism.rl(path);
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(id(name)).orElseThrow();
    }

    static ChemicalResource chemical(GameTestHelper test, String name) {
        var registry = test.getLevel().registryAccess().lookupOrThrow(MekanismRegistries.Keys.CHEMICAL);
        return ChemicalResource.of(registry.getOrThrow(ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, id(name))));
    }

    static Storage<ChemicalResource> chemicals(GameTestHelper test, Direction side) {
        var storage = ChemicalBridge.toFabric(Capabilities.CHEMICAL.block().getCapability(
                test.getLevel(), test.absolutePos(POS), side));
        test.assertTrue(storage != null, "Нет доступа к химикатам со стороны " + side);
        return storage;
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
        test.assertTrue(ItemStack.matches(new ItemStack(item(id)), getItem(be, OUTPUT)), "Ожидается один " + id);
        test.assertTrue(getItem(be, INPUT).isEmpty() && getItem(be, EXTRA).isEmpty(), "После операции остались ингредиенты");
        test.assertValueEqual(0, chemicalAmount(be), "После операции остался химикат");
        test.assertValueEqual(0, progress(be), "Прогресс после операции");
    }
}
