package owmii.powah.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import owmii.powah.api.FluidCoolantConfig;
import owmii.powah.api.MagmatorFuelValue;
import owmii.powah.api.PassiveHeatSourceConfig;
import owmii.powah.api.PowahAPI;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tier;
import owmii.powah.block.discharger.EnergyDischargerBlockEntity;
import owmii.powah.block.energycell.EnergyCellBlockEntity;
import owmii.powah.block.furnator.FurnatorBlockEntity;
import owmii.powah.block.magmator.MagmatorBlockEntity;
import owmii.powah.block.solar.SolarBlockEntity;
import owmii.powah.block.thermo.ThermoBlockEntity;
import owmii.powah.components.PowahComponents;
import owmii.powah.item.Itms;
import owmii.powah.recipe.ReactorFuel;
import team.reborn.energy.api.EnergyStorage;

/**
 * Серверные GameTest Fabric-порта Powah: машины работают через Transfer API Fabric и Team Reborn Energy,
 * data maps читаются из датапака мода.
 */
public class PowahGameTests {
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    @GameTest
    public void dataMapsAreLoadedFromDatapack(GameTestHelper helper) {
        // #c:lava раскрыт в обе лавы, значения из data/powah/data_maps
        helper.assertValueEqual(10000, PowahAPI.getMagmaticFluidEnergyProduced(Fluids.LAVA), "magmator fuel: lava");
        helper.assertValueEqual(10000, PowahAPI.getMagmaticFluidEnergyProduced(Fluids.FLOWING_LAVA), "magmator fuel: flowing lava");
        helper.assertValueEqual(0, PowahAPI.getCoolant(Fluids.WATER).orElse(Integer.MIN_VALUE), "coolant: water");
        helper.assertValueEqual(800, PowahAPI.getHeatSource(Blocks.MAGMA_BLOCK), "heat source: magma block");
        helper.assertValueEqual(1000, PowahAPI.getHeatSource(Fluids.LAVA), "heat source: lava");
        helper.assertValueEqual(48, PowahAPI.getSolidCoolant(Items.ICE).amount(), "solid coolant: ice");
        var fuel = ReactorFuel.getFuel(Itms.URANINITE.get());
        helper.assertTrue(fuel != null && fuel.fuelAmount() == 100, "reactor fuel: uraninite");
        helper.assertTrue(MagmatorFuelValue.DATA_MAP_TYPE.asMap().size() >= 2, "magmator fuel map has lava entries");
        helper.assertTrue(FluidCoolantConfig.DATA_MAP_TYPE.get(Fluids.LAVA) == null, "lava is not a coolant");
        helper.assertTrue(PassiveHeatSourceConfig.BLOCK_DATA_MAP.get(Blocks.STONE) == null, "stone is not a heat source");
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void furnatorBurnsCoalInsertedThroughItemStorage(GameTestHelper helper) {
        helper.setBlock(MACHINE, Blcks.FURNATOR.get(Tier.BASIC));
        var storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP);
        helper.assertTrue(storage != null, "furnator exposes ItemStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(1L, storage.insert(ItemVariant.of(Items.COAL), 1, tx), "coal accepted");
            tx.commit();
        }
        helper.succeedWhen(() -> {
            var furnator = helper.getBlockEntity(MACHINE, FurnatorBlockEntity.class);
            helper.assertTrue(furnator.getEnergy().getStored() > 0, "furnator produced energy");
        });
    }

    @GameTest(maxTicks = 200)
    public void magmatorTakesBucketAsThousandMillibucketsAndBurnsIt(GameTestHelper helper) {
        helper.setBlock(MACHINE, Blcks.MAGMATOR.get(Tier.BASIC));
        var storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP);
        helper.assertTrue(storage != null, "magmator exposes FluidStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(FluidConstants.BUCKET, storage.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, tx),
                    "one bucket of lava accepted");
            tx.commit();
        }
        var magmator = helper.getBlockEntity(MACHINE, MagmatorBlockEntity.class);
        helper.assertValueEqual(1000, magmator.getTank().getFluidAmount(), "bucket = 1000 mB in the tank");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(0L, storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx), "water is not magmator fuel");
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(magmator.getEnergy().getStored() > 0, "magmator produced energy");
            helper.assertTrue(magmator.getTank().getFluidAmount() < 1000, "magmator consumed lava");
        });
    }

    @GameTest(maxTicks = 200)
    public void thermoGeneratorRunsOnWaterOverMagma(GameTestHelper helper) {
        helper.setBlock(MACHINE, Blocks.MAGMA_BLOCK);
        var thermoPos = MACHINE.above();
        helper.setBlock(thermoPos, Blcks.THERMO_GENERATOR.get(Tier.BASIC));
        var storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(thermoPos), Direction.NORTH);
        helper.assertTrue(storage != null, "thermo exposes FluidStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(FluidConstants.BUCKET, storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx),
                    "water accepted as coolant");
            tx.commit();
        }
        helper.succeedWhen(() -> {
            var thermo = helper.getBlockEntity(thermoPos, ThermoBlockEntity.class);
            helper.assertTrue(thermo.getEnergy().getStored() > 0, "thermo generator produced energy");
        });
    }

    @GameTest(maxTicks = 300, skyAccess = true)
    public void solarPanelGeneratesInDaylight(GameTestHelper helper) {
        helper.setTime(6000);
        helper.setBlock(MACHINE, Blcks.SOLAR_PANEL.get(Tier.BASIC));
        helper.succeedWhen(() -> {
            var solar = helper.getBlockEntity(MACHINE, SolarBlockEntity.class);
            helper.assertTrue(solar.getEnergy().getStored() > 0, "solar panel produced energy");
        });
    }

    @GameTest(maxTicks = 100)
    public void energyCellWorksWithTeamRebornEnergyTransactions(GameTestHelper helper) {
        helper.setBlock(MACHINE, Blcks.ENERGY_CELL.get(Tier.BASIC));
        // ёмкость ячейки выставляется в первом тике
        helper.runAfterDelay(5, () -> {
            var storage = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.WEST);
            helper.assertTrue(storage != null, "energy cell exposes EnergyStorage");
            helper.assertTrue(storage.supportsInsertion() && storage.supportsExtraction(), "cell side is open both ways");
            try (var tx = Transaction.openOuter()) {
                helper.assertValueEqual(1000L, storage.insert(1000, tx), "cell accepts energy");
                tx.abort();
            }
            helper.assertValueEqual(0L, storage.getAmount(), "aborted insert left the cell empty");
            try (var tx = Transaction.openOuter()) {
                storage.insert(1000, tx);
                tx.commit();
            }
            var cell = helper.getBlockEntity(MACHINE, EnergyCellBlockEntity.class);
            helper.assertValueEqual(1000L, cell.getEnergy().getStored(), "committed insert reached the cell");
            helper.succeed();
        });
    }

    /**
     * Источник — творческая ячейка (только выдача). Две обычные ячейки с открытыми на выдачу сторонами
     * гоняют энергию туда-обратно через кабель — так ведёт себя и оригинал, поэтому для теста это не подходит.
     */
    @GameTest(maxTicks = 200)
    public void cableMovesEnergyFromSourceToCell(GameTestHelper helper) {
        var source = new BlockPos(1, 1, 1);
        var cable = new BlockPos(2, 1, 1);
        var target = new BlockPos(3, 1, 1);
        helper.setBlock(source, Blcks.ENERGY_CELL.get(Tier.CREATIVE));
        helper.setBlock(target, Blcks.ENERGY_CELL.get(Tier.BASIC));
        helper.setBlock(cable, Blcks.ENERGY_CABLE.get(Tier.BASIC));
        helper.succeedWhen(() -> {
            var targetCell = helper.getBlockEntity(target, EnergyCellBlockEntity.class);
            helper.assertTrue(targetCell.getEnergy().getStored() > 0, "energy reached the cell through the cable");
        });
    }

    @GameTest(maxTicks = 200)
    public void dischargerDrainsChargedBattery(GameTestHelper helper) {
        helper.setBlock(MACHINE, Blcks.ENERGY_DISCHARGER.get(Tier.BASIC));
        var battery = new ItemStack(Itms.BATTERY.get(Tier.BASIC));
        battery.set(PowahComponents.ENERGY_STORED, 50_000L);
        var storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP);
        helper.assertTrue(storage != null, "discharger exposes ItemStorage");
        try (var tx = Transaction.openOuter()) {
            helper.assertValueEqual(1L, storage.insert(ItemVariant.of(battery), 1, tx), "battery accepted");
            tx.commit();
        }
        helper.succeedWhen(() -> {
            var discharger = helper.getBlockEntity(MACHINE, EnergyDischargerBlockEntity.class);
            helper.assertTrue(discharger.getEnergy().getStored() > 0, "discharger took energy from the battery");
        });
    }
}
