package mekanism.port.tests;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.upgrade.UpgradeIds;
import mekanism.common.Mekanism;
import mekanism.common.content.transporter.TransporterStack;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.factory.TileEntityItemStackChemicalToItemStackFactory;
import mekanism.common.tile.machine.TileEntityCrusher;
import mekanism.common.tile.machine.TileEntityElectricPump;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityEnrichmentChamber;
import mekanism.common.tile.machine.TileEntityPurificationChamber;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.tile.transmitter.TileEntityLogisticalTransporter;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;

import static mekanism.common.content.blocktype.FactoryType.*;
import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tier.FactoryTier.*;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static mekanism.common.tile.component.config.DataType.OUTPUT_2;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class ProductionTests {
    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Mekanism.rl(name)).orElseThrow();
    }

    private static void supply(GameTestHelper test, BlockPos pos, Item item, int count) {
        fill(test, ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), UP), ItemVariant.of(item), count);
    }

    @GameTest(structure = ROOM)
    public void waterElectrolysis(GameTestHelper test) {
        var separator = place(test, A, ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(separator, FLUID, WEST, INPUT);
        side(separator, ENERGY, DOWN, INPUT);
        var input = FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(A), WEST);
        fill(test, input, FluidVariant.of(Fluids.WATER), 162);
        test.assertValueEqual(2L, separator.fluidTank.amountAsLong(), "Перевод капель в mB");
        test.assertValueEqual(separator.energyContainer().getEnergyPerTick(), 4, "Две единицы водорода по 2 FE");
        charge(test, A, DOWN, 4);
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(separator.fluidTank.isEmpty() && separator.energyContainer().isEmpty(), "Расход воды и энергии");
            test.assertValueEqual(chemical(test, "hydrogen"), separator.leftTank.resource(), "Левый газ");
            test.assertValueEqual(2L, separator.leftTank.amountAsLong(), "Водород");
            test.assertValueEqual(chemical(test, "oxygen"), separator.rightTank.resource(), "Правый газ");
            test.assertValueEqual(1L, separator.rightTank.amountAsLong(), "Кислород");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 2300)
    public void oreTripling(GameTestHelper test) {
        runLine(test, List.of(PURIFICATION_CHAMBER.value(), CRUSHER.value(), ENRICHMENT_CHAMBER.value(), ENERGIZED_SMELTER.value()));
    }

    @GameTest(structure = ROOM, maxTicks = 2300)
    public void factoryTripling(GameTestHelper test) {
        runLine(test, List.of(getFactory(BASIC, PURIFYING).value(), getFactory(ADVANCED, CRUSHING).value(),
                getFactory(ELITE, ENRICHING).value(), getFactory(ULTIMATE, SMELTING).value()));
    }

    private static IChemicalTank oxygen(TileEntityConfigurableMachine tile) {
        return tile instanceof TileEntityPurificationChamber chamber ? chamber.chemicalTank
                : ((TileEntityItemStackChemicalToItemStackFactory<?, ?>) tile).getChemicalTank();
    }

    private static void runLine(GameTestHelper test, List<Block> blocks) {
        var pumpPos = A.south(3).below();
        var pump = place(test, pumpPos, ELECTRIC_PUMP.value(), TileEntityElectricPump.class);
        test.setBlock(pumpPos.below(), Blocks.WATER);
        for (int i = 1; i <= 3; i++) test.setBlock(A.south(i), BASIC_MECHANICAL_PIPE.value());
        var separator = place(test, A, ELECTROLYTIC_SEPARATOR.value(), TileEntityElectrolyticSeparator.class);
        side(separator, FLUID, SOUTH, INPUT);
        side(separator, ENERGY, DOWN, INPUT);
        eject(separator, CHEMICAL, EAST, OUTPUT_2);
        test.setBlock(A.east(), BASIC_PRESSURIZED_TUBE.value());

        var tube = test.getBlockEntity(A.east(), TileEntityPressurizedTube.class).getTransmitter();
        var stages = new TileEntityConfigurableMachine[4];
        var links = new TileEntityLogisticalTransporter[4];
        for (int i = 0; i < stages.length; i++) {
            var pos = A.east(2 + 2 * i);
            var machine = stages[i] = place(test, pos, blocks.get(i), TileEntityConfigurableMachine.class);
            if (machine instanceof TileEntityFactory<?> factory && !factory.isSorting()) factory.toggleSorting();
            side(machine, ENERGY, DOWN, INPUT);
            side(machine, ITEM, i == 0 ? UP : WEST, INPUT);
            eject(machine, ITEM, EAST, OUTPUT);
            test.setBlock(pos.east(), BASIC_LOGISTICAL_TRANSPORTER.value());
            links[i] = test.getBlockEntity(pos.east(), TileEntityLogisticalTransporter.class);
        }
        var purifier = stages[0];
        side(purifier, CHEMICAL, WEST, INPUT);
        test.setBlock(A.east(10), Blocks.BARREL);
        var barrel = test.getBlockEntity(A.east(10), BarrelBlockEntity.class);

        var source = place(test, A.below().west(), ULTIMATE_ENERGY_CUBE.value(), TileEntityEnergyCube.class);
        side(source, ENERGY, WEST, INPUT);
        eject(source, ENERGY, EAST, OUTPUT);
        for (int i = 0; i <= 8; i++) test.setBlock(A.below().east(i), BASIC_UNIVERSAL_CABLE.value());
        var cable = test.getBlockEntity(A.below(), TileEntityUniversalCable.class).getTransmitter();
        charge(test, A.below().west(), WEST, 75_000);
        charge(test, pumpPos, SOUTH, pump.energyContainer().getEnergyPerTick());

        // Каждый участок состоит из одного транспортёра. Один груз виден в нём несколько тиков.
        var products = List.of(item("clump_iron"), item("dirty_dust_iron"), item("dust_iron"), Items.IRON_INGOT);
        Set<TransporterStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        var counts = new int[4];
        test.onEachTick(() -> {
            for (int i = 0; i < links.length; i++) {
                for (var stack : links[i].getTransmitter().getTransit()) {
                    if (seen.add(stack)) {
                        test.assertValueEqual(products.get(i), stack.getItemType().getItem(), "Продукт " + i);
                        counts[i] += stack.size();
                    }
                }
            }
        });
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(!oxygen(purifier).isEmpty(), "Нет подачи кислорода");
            test.assertValueEqual(500L, oxygen(purifier).amountAsLong() + tube.getTransmitterNetworkNN().getBuffer().amount()
                    + separator.rightTank.amountAsLong(), "Кислород из ведра");
            test.assertValueEqual(1_000L, separator.leftTank.amountAsLong(), "Водород из ведра");
        }).thenExecute(() -> supply(test, A.east(2), Items.IRON_ORE, 1))
          .thenWaitUntil(() -> test.assertValueEqual(3, barrel.countItem(Items.IRON_INGOT), "Выход линии"))
          .thenExecuteAfter(20, () -> {
              long stored = source.energyContainer().getAmountAsLong() + cable.getTransmitterNetworkNN().getBuffer()
                      + separator.energyContainer().getAmountAsLong();
              for (int i = 0; i < stages.length; i++) {
                  test.assertValueEqual(3, counts[i], "Количество " + products.get(i));
                  stored += stages[i].getEnergyContainer().getAmountAsLong();
                  test.assertTrue(stages[i].getInventorySlots().stream().allMatch(slot -> slot.isEmpty()), "Остаток на этапе " + i);
              }
              // Эталон на штатных данных: 500 × 4 + 200 × (10 + 3 × (8 + 5 + 5)).
              long left = oxygen(purifier).amountAsLong() + tube.getTransmitterNetworkNN().getBuffer().amount()
                      + separator.rightTank.amountAsLong();
              System.out.println("Mekanism line " + blocks.getFirst() + " ticks=" + test.getTick() + " FE=" + (75_000 - stored)
                      + " oxygen=" + left);
              test.assertValueEqual(75_000 - stored, 14_800L, "Энергия электролиза и четырёх стадий");
              test.assertValueEqual(3, barrel.countItem(Items.IRON_INGOT), "Дублирование слитков");
              // Штатный randomizedConsumption не гарантирует ровно 200 единиц расхода.
              long remaining = oxygen(purifier).amountAsLong();
              test.assertTrue(remaining > 0 && left < 500, "Расход кислорода");
              // Часть кислорода остаётся в единственной трубе перед заполненной камерой.
              // Сохраняем долю сети тем же путём, что и при записи чанка.
              var pipe = test.getBlockEntity(A.east(), TileEntityPressurizedTube.class);
              var savedTube = (TileEntityPressurizedTube) snapshot(test, pipe);
              var share = savedTube.getTransmitter().getShare();
              test.assertValueEqual(tube.getTransmitterNetworkNN().getBuffer(), share, "Остаток в газовой сети после загрузки");
              var restored = restore(test, purifier);
              test.assertValueEqual(remaining, oxygen(restored).amountAsLong(), "Остаток кислорода после загрузки");
              test.assertValueEqual(chemical(test, "oxygen"), oxygen(restored).resource(), "Тип остатка");
              var savedSeparator = (TileEntityElectrolyticSeparator) restore(test, separator);
              test.assertValueEqual(1_000L, savedSeparator.leftTank.amountAsLong(), "Остаток водорода после загрузки");
              test.assertValueEqual(left, oxygen(restored).amountAsLong() + share.amount() + savedSeparator.rightTank.amountAsLong(),
                      "Баланс кислорода после загрузки");
          }).thenSucceed();
    }

    private static BlockEntity snapshot(GameTestHelper test, BlockEntity tile) {
        var level = test.getLevel();
        var pos = tile.getBlockPos();
        var saved = tile.saveWithFullMetadata(level.registryAccess());
        var restored = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess());
        test.assertTrue(restored != null && restored != tile, "Загрузка машины из NBT");
        return restored;
    }

    private static TileEntityConfigurableMachine restore(GameTestHelper test, TileEntityConfigurableMachine tile) {
        long energy = tile.getEnergyContainer().getAmountAsLong();
        var restored = (TileEntityConfigurableMachine) snapshot(test, tile);
        test.getLevel().removeBlockEntity(tile.getBlockPos());
        test.getLevel().setBlockEntity(restored);
        test.assertValueEqual(energy, restored.getEnergyContainer().getAmountAsLong(), "Остаток FE после загрузки");
        return restored;
    }

    private static int count(TileEntityConfigurableMachine machine, Item target) {
        return machine.getInventorySlots().stream().map(slot -> slot.asItemStack())
                .mapToInt(stack -> stack.is(target) ? stack.getCount() : 0).sum();
    }

    @GameTest(structure = ROOM, maxTicks = 230)
    public void parallelSmelting(GameTestHelper test) {
        var tiers = List.of(BASIC, ADVANCED, ELITE, ULTIMATE);
        int[] lanes = {3, 5, 7, 9};
        for (int i = 0; i < lanes.length; i++) {
            var tier = tiers.get(i);
            var pos = A.east(i * 2);
            TileEntityFactory<?> factory = place(test, pos, getFactory(tier, SMELTING).value(), TileEntityFactory.class);
            if (!factory.isSorting()) factory.toggleSorting();
            int processes = lanes[i];
            side(factory, ITEM, UP, INPUT);
            side(factory, ENERGY, DOWN, INPUT);
            test.assertValueEqual(processes, tier.processes, "Число линий " + tier);
            test.assertValueEqual(200, factory.getTicksRequired(), "Длительность " + tier);
            test.assertValueEqual(5, factory.energyContainer().getEnergyPerTick(), "FE на процесс " + tier);
            charge(test, pos, DOWN, processes * 1_000L);
            supply(test, pos, item("dust_iron"), processes);
            test.runAtTickTime(199, () -> {
                for (int lane = 0; lane < processes; lane++) {
                    test.assertValueEqual(199, factory.getProgress(lane), "Прогресс " + tier + " #" + lane);
                }
                test.assertValueEqual(0, count(factory, Items.IRON_INGOT), "Ранняя выдача " + tier);
                test.assertValueEqual(5L * processes, factory.energyContainer().getAmountAsLong(), "Остаток на 199-м тике " + tier);
            });
            test.runAtTickTime(200, () -> {
                test.assertValueEqual(processes, count(factory, Items.IRON_INGOT), "Выпуск за цикл " + tier);
                test.assertTrue(factory.energyContainer().isEmpty(), "Расход за цикл " + tier);
            });
        }
        test.runAtTickTime(201, test::succeed);
    }

    @GameTest(structure = ROOM)
    public void crusherUpgrades(GameTestHelper test) {
        var crusher = place(test, A, CRUSHER.value(), TileEntityCrusher.class);
        side(crusher, ENERGY, DOWN, INPUT);
        side(crusher, ITEM, UP, INPUT);
        var registry = test.getLevel().registryAccess();
        var upgrades = registry.lookupOrThrow(MekanismRegistries.Keys.UPGRADES);
        test.assertValueEqual(200, crusher.getTicksRequired(), "Базовая длительность");
        test.assertValueEqual(8, crusher.energyContainer().getEnergyPerTick(), "Базовый расход FE");
        test.assertValueEqual(8, crusher.getComponent().addUpgrades(registry, upgrades.getOrThrow(UpgradeIds.SPEED), 8), "Установка скорости");
        test.assertValueEqual(20, crusher.getTicksRequired(), "Длительность с ускорением");
        test.assertValueEqual(800, crusher.energyContainer().getEnergyPerTick(), "Расход с ускорением");
        test.assertValueEqual(8, crusher.getComponent().addUpgrades(registry, upgrades.getOrThrow(UpgradeIds.ENERGY), 8), "Установка энергии");
        test.assertValueEqual(80, crusher.energyContainer().getEnergyPerTick(), "Расход после экономии");
        charge(test, A, DOWN, 1_600);
        supply(test, A, item("clump_iron"), 1);
        test.runAtTickTime(19, () -> {
            test.assertValueEqual(19, crusher.getRecipeProgress(), "Прогресс дробления");
            test.assertValueEqual(80L, crusher.energyContainer().getAmountAsLong(), "Последний тик");
        });
        test.runAtTickTime(20, () -> {
            test.assertValueEqual(1, count(crusher, item("dirty_dust_iron")), "Выход за 20 тиков");
            test.assertTrue(crusher.energyContainer().isEmpty(), "Расход за 20 тиков");
            test.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 220)
    public void rawIronEnrichment(GameTestHelper test) {
        var machine = place(test, A, ENRICHMENT_CHAMBER.value(), TileEntityEnrichmentChamber.class);
        side(machine, ENERGY, DOWN, INPUT);
        side(machine, ITEM, UP, INPUT);
        charge(test, A, DOWN, 1_000);
        supply(test, A, Items.RAW_IRON, 3);
        test.startSequence().thenWaitUntil(() -> {
            test.assertValueEqual(4, count(machine, item("dust_iron")), "Обогащение трёх единиц сырого железа");
            test.assertTrue(machine.energyContainer().isEmpty() && count(machine, Items.RAW_IRON) == 0, "Расход сырья и энергии");
        }).thenSucceed();
    }
}
