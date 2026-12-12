package rearth.oritech.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import rearth.oritech.block.entity.generators.BasicGeneratorEntity;
import rearth.oritech.block.entity.processing.PulverizerBlockEntity;
import rearth.oritech.init.BlockContent;
import team.reborn.energy.api.EnergyStorage;

/**
 * Одноблочные машины эпохи 6: работают через Fabric Transfer API и Team Reborn Energy —
 * так их видят трубы, кабели и другие моды сборки.
 */
public class OritechMachineGameTests {
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    @GameTest(maxTicks = 200)
    public void basicGeneratorBurnsCoalFromItemStorage(GameTestHelper helper) {
        helper.setBlock(MACHINE, BlockContent.BASIC_GENERATOR.get());
        var items = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP);
        helper.assertTrue(items != null, "generator exposes ItemStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(1L, items.insert(ItemVariant.of(Items.COAL), 1, tx), "coal accepted");
            tx.commit();
        }
        helper.succeedWhen(() -> {
            var generator = helper.getBlockEntity(MACHINE, BasicGeneratorEntity.class);
            helper.assertTrue(generator.getEnergyStorage().getAmountAsLong() > 0, "generator produced energy from coal");
        });
    }

    @GameTest(maxTicks = 400)
    public void pulverizerGrindsBoneWithTeamRebornEnergy(GameTestHelper helper) {
        helper.setBlock(MACHINE, BlockContent.PULVERIZER.get());
        var level = helper.getLevel();
        var pos = helper.absolutePos(MACHINE);
        var energy = EnergyStorage.SIDED.find(level, pos, Direction.NORTH);
        helper.assertTrue(energy != null && energy.supportsInsertion(), "pulverizer accepts energy");
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(energy.insert(100_000, tx) > 0, "energy inserted");
            tx.commit();
        }
        // буфер машины меньше, чем нужно на рецепт: подаём энергию каждый тик, как кабель
        helper.onEachTick(() -> {
            try (var tx = Transaction.openOuter()) {
                energy.insert(100_000, tx);
                tx.commit();
            }
        });
        var items = ItemStorage.SIDED.find(level, pos, Direction.UP);
        helper.assertTrue(items != null, "pulverizer exposes ItemStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(1L, items.insert(ItemVariant.of(Items.BONE), 1, tx), "bone accepted");
            tx.commit();
        }
        helper.succeedWhen(() -> {
            var pulverizer = helper.getBlockEntity(MACHINE, PulverizerBlockEntity.class);
            var inventory = pulverizer.inventory;
            var meal = 0;
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getResource(slot).is(Items.BONE_MEAL)) meal += inventory.getAmountAsInt(slot);
            }
            var slots = new StringBuilder();
            for (int slot = 0; slot < inventory.size(); slot++) slots.append(inventory.getResource(slot)).append('x').append(inventory.getAmountAsInt(slot)).append(' ');
            helper.assertTrue(meal >= 6, "bone ground into bone meal: " + meal + "; energy " + pulverizer.getEnergyStorage().getAmountAsLong() + ", progress " + pulverizer.progress.get() + ", slots " + slots);
        });
    }
}
