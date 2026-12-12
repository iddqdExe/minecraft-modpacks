package mekanism.port.tests;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.upgrade.Upgrade;
import mekanism.common.Mekanism;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

class DeepRig {
    final GameTestHelper test;
    private final List<EnergyStorage> consumers = new ArrayList<>();

    DeepRig(GameTestHelper test) {
        this.test = test;
        // Внешнее питание через TR Energy. Никакого доступа на запись к внутренним буферам.
        test.onEachTick(() -> {
            try (var tx = Transaction.openOuter()) {
                for (var consumer : consumers) {
                    if (consumer.getAmount() < consumer.getCapacity()) consumer.insert(100_000, tx);
                }
                tx.commit();
            }
        });
    }

    <T extends TileEntityConfigurableMachine> T machine(BlockPos pos, Block block, Class<T> type) {
        var tile = place(test, pos, block, type);
        for (var transmission : List.of(ITEM, CHEMICAL, FLUID)) {
            var config = tile.getConfig().getConfig(transmission);
            if (config != null) {
                config.setEjecting(false);
                for (var dir : Direction.values()) side(tile, transmission, dir, DataType.NONE);
            }
        }
        side(tile, ENERGY, DOWN, INPUT);
        consumers.add(port(test, pos, DOWN));
        return tile;
    }

    void upgrade(TileEntityConfigurableMachine tile, ResourceKey<Upgrade> key) {
        var registry = test.getLevel().registryAccess();
        var type = registry.lookupOrThrow(MekanismRegistries.Keys.UPGRADES).getOrThrow(key);
        test.assertValueEqual(tile.getComponent().addUpgrades(registry, type, 8), 8, "Установка " + key);
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Mekanism.rl(name)).orElseThrow();
    }

    void supply(BlockPos pos, Direction dir, Item item, int count) {
        fill(test, ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), dir), ItemVariant.of(item), count);
    }

    void water(BlockPos pos, long mb) {
        fill(test, DeepTower.fluid(test, pos, UP), FluidVariant.of(Fluids.WATER), mb * 81);
    }

    void gas(IChemicalTank tank, String name, long amount) {
        test.assertValueEqual(tank.amountAsLong(), amount, "Количество " + name);
        test.assertValueEqual(tank.resource(), chemical(test, name), "Химикат " + name);
    }

    void batch(TileEntityConfigurableMachine tile, Item product, int expected) {
        int count = 0;
        for (var slot : tile.getInventorySlots()) {
            var stack = slot.asItemStack();
            if (stack.is(product)) count += stack.getCount();
        }
        test.assertValueEqual(count, expected, "Партия " + product);
    }

    void empty(TileEntityConfigurableMachine tile) {
        test.assertTrue(tile.getInventorySlots().stream().allMatch(slot -> slot.isEmpty()), "Остаток в " + tile.getBlockState());
    }
}
