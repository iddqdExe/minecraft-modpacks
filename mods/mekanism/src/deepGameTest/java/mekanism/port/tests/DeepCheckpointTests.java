package mekanism.port.tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import mekanism.common.registries.MekanismFluids;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.tile.machine.TileEntityChemicalCrystallizer;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalInjectionChamber;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityPurificationChamber;
import mekanism.common.tile.machine.TileEntityResistiveHeater;
import mekanism.common.tile.multiblock.TileEntityThermalEvaporationController;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static mekanism.port.tests.DeepLine.INJECT;
import static mekanism.port.tests.DeepTower.*;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class DeepCheckpointTests {
    private static final Path ADDRESS = Path.of("line-position.txt");

    @GameTest(structure = ROOM, maxTicks = 6_000)
    public void persistentLine(GameTestHelper test) throws IOException {
        test.assertTrue(Path.of("").toAbsolutePath().normalize().endsWith(Path.of("build", "gametest", "deep-checkpoint")),
                "Для сохранения нужен отдельный мир");
        String head = System.getProperty("mekanism.test.head");
        if ("save".equals(System.getProperty("mekanism.test.checkpoint"))) {
            Files.deleteIfExists(ADDRESS);
            save(test, head);
        } else {
            var lines = Files.readAllLines(ADDRESS);
            test.assertValueEqual(lines.getFirst(), head, "Ревизия мира");
            resume(test, BlockPos.of(Long.parseLong(lines.getLast())));
        }
    }

    private static void save(GameTestHelper test, String head) {
        var line = new DeepSlurryLine(test);
        var crystal = line.crystallizer;
        line.wash(Items.IRON_ORE, 1, 1_000, 5_000)
                .thenExecute(() -> {
                    test.setBlock(OUT.east(), Blocks.AIR);
                    line.tower.water(107);
                    for (int tick = 1; tick <= 30; tick++) test.runAfterDelay(tick, line.tower::heat);
                }).thenWaitUntil(() -> test.assertValueEqual(crystal.getRecipeProgress(), 100, "Половина цикла"))
                .thenExecute(() -> {
                    crystal.setControlType(RedstoneControl.HIGH);
                    crystal.setChanged();
                }).thenExecuteAfter(5, () -> {
                    checkState(test, line.tower.controller, crystal);
                    test.getLevel().getServer().saveEverything(true, true, true);
                    // Вне мира передаём только ревизию и координаты. Вторая JVM читает содержимое из чанков и данных уровня.
                    try {
                        Files.write(ADDRESS, List.of(head, Long.toString(test.absolutePos(INJECT).asLong())));
                    } catch (IOException e) {
                        throw test.assertionException(e.toString());
                    }
                }).thenSucceed();
    }

    private static void checkState(GameTestHelper test, TileEntityThermalEvaporationController controller, TileEntityChemicalCrystallizer crystal) {
        var tower = controller.getMultiblock();
        test.assertTrue(tower.isFormed() && tower.getTemperature() > 310, "Потеря тепла испарителя");
        test.assertValueEqual(tower.inputTank.resource().getFluid(), Fluids.WATER, "Вода в испарителе");
        test.assertValueEqual(tower.inputTank.amountAsLong(), 7L, "Остаток воды в башне");
        test.assertValueEqual(tower.outputTank.resource(), MekanismFluids.BRINE.asResource(), "Рассол в испарителе");
        test.assertValueEqual(tower.outputTank.amountAsLong(), 10L, "Остаток рассола в башне");
        test.assertValueEqual(crystal.getRecipeProgress(), 100, "Сохранённые тики кристаллизатора");
        test.assertValueEqual(crystal.getControlType(), RedstoneControl.HIGH, "Пауза кристаллизатора");
        test.assertValueEqual(crystal.inputTank.resource(), chemical(test, "clean_iron"), "Чистая суспензия");
        test.assertValueEqual(crystal.inputTank.amountAsLong(), 1_000L, "Содержимое кристаллизатора");
        test.assertValueEqual(crystal.energyContainer().getAmountAsLong(), crystal.energyContainer().getCapacityAsLong(), "Заряд кристаллизатора");
        System.out.println("Deep checkpoint progress=" + crystal.getRecipeProgress() + " clean=" + crystal.inputTank.amountAsLong()
                + " water=7 brine=10 T=" + tower.getTemperature());
    }

    private static void resume(GameTestHelper test, BlockPos origin) {
        var level = test.getLevel();
        var offset = origin.subtract(INJECT);
        int x0 = offset.getX() >> 4;
        int z0 = offset.getZ() >> 4;
        for (int x = x0; x <= (offset.getX() + 15) >> 4; x++) {
            for (int z = z0; z <= (offset.getZ() + 11) >> 4; z++) level.setChunkForced(x, z, true);
        }
        var tower = (TileEntityThermalEvaporationController) level.getBlockEntity(offset.offset(CONTROL));
        var heater = (TileEntityResistiveHeater) level.getBlockEntity(offset.offset(HEATER));
        var crystal = (TileEntityChemicalCrystallizer) level.getBlockEntity(origin.west());
        var chloride = (TileEntityChemicalInfuser) level.getBlockEntity(origin.north());
        var separator = (TileEntityElectrolyticSeparator) level.getBlockEntity(origin.north().east());
        var injector = (TileEntityChemicalInjectionChamber) level.getBlockEntity(origin);
        var purifier = (TileEntityPurificationChamber) level.getBlockEntity(origin.east());
        var barrel = (BarrelBlockEntity) level.getBlockEntity(origin.east(5));
        test.assertTrue(tower != null && heater != null && crystal != null && chloride != null && separator != null
                && injector != null && purifier != null && barrel != null, "Неполная линия в сохранённых чанках");
        var consumers = new ArrayList<EnergyStorage>();
        test.onEachTick(() -> {
            try (var tx = Transaction.openOuter()) {
                for (var port : consumers) port.insert(100_000, tx);
                tx.commit();
            }
        });
        test.startSequence().thenWaitUntil(() -> test.assertTrue(tower.getMultiblock().isFormed(), "Башня не собралась после входа"))
                .thenExecute(() -> {
                    checkState(test, tower, crystal);
                    test.assertValueEqual(heater.energyContainer().getEnergyPerTick(), 25_000, "Режим нагревателя");
                    test.assertValueEqual(chloride.centerTank.resource(), chemical(test, "hydrogen_chloride"), "Сохранённый HCl");
                    test.assertValueEqual(chloride.centerTank.amountAsLong(), 1_000L, "Объём HCl");
                    test.assertValueEqual(purifier.chemicalTank.amountAsLong() + separator.rightTank.amountAsLong(), 1_000L, "Сохранённый O₂");
                    test.assertTrue(injector.chemicalTank.isEmpty() && barrel.isEmpty(), "Преждевременная передача");
                    // Возвращаем только внешнее питание и включаем автовыброс. Всё сырьё и реагенты остались в мире.
                    for (int dx = -1; dx <= 4; dx++) {
                        var pos = origin.east(dx);
                        var tile = (TileEntityConfigurableMachine) level.getBlockEntity(pos);
                        consumers.add(EnergyStorage.SIDED.find(level, pos, DOWN));
                        eject(tile, ITEM, EAST, OUTPUT);
                    }
                    eject(chloride, CHEMICAL, SOUTH, OUTPUT);
                    crystal.setControlType(RedstoneControl.DISABLED);
                }).thenWaitUntil(() -> test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), 5, "Выход после загрузки"))
                .thenExecuteAfter(40, () -> {
                    test.assertTrue(crystal.inputTank.isEmpty() && crystal.getRecipeProgress() == 0, "Остаток после кристаллизации");
                    for (int dx = -1; dx <= 4; dx++) {
                        var tile = (TileEntityConfigurableMachine) level.getBlockEntity(origin.east(dx));
                        test.assertTrue(tile.getInventorySlots().stream().allMatch(slot -> slot.isEmpty()), "Остаток на участке " + dx);
                    }
                    test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), 5, "Повторная выдача после загрузки");
                    for (int x = x0; x <= (offset.getX() + 15) >> 4; x++) {
                        for (int z = z0; z <= (offset.getZ() + 11) >> 4; z++) level.setChunkForced(x, z, false);
                    }
                }).thenSucceed();
    }
}
