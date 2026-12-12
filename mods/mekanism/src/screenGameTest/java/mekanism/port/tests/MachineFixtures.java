package mekanism.port.tests;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mekanism.api.MekanismRegistries;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.IChemicalTank;
import mekanism.common.Mekanism;
import mekanism.common.command.builders.Builders;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.machine.TileEntityChemicalCrystallizer;
import mekanism.common.tile.machine.TileEntityChemicalDissolutionChamber;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalInjectionChamber;
import mekanism.common.tile.machine.TileEntityChemicalWasher;
import mekanism.common.tile.machine.TileEntityPigmentExtractor;
import mekanism.common.tile.machine.TileEntityPigmentMixer;
import mekanism.common.tile.multiblock.TileEntityBoilerCasing;
import mekanism.common.tile.multiblock.TileEntityInductionCasing;
import mekanism.common.tile.multiblock.TileEntityThermalEvaporationController;
import mekanism.port.neo.transfer.fluid.FluidResource;
import mekanism.port.neo.transfer.item.ItemResource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class MachineFixtures {
    private MachineFixtures() {}

    // Ключ — блок в мире. Общие меню проверяем и на разных вариантах слотов фабрик.
    private static final List<String> MACHINES = List.of(
            "chemical_injection_chamber", "chemical_dissolution_chamber", "chemical_washer", "chemical_crystallizer",
            "chemical_infuser", "chemical_oxidizer", "rotary_condensentrator", "resistive_heater", "fuelwood_heater",
            "pressurized_reaction_chamber", "solar_neutron_activator", "osmium_compressor", "metallurgic_infuser",
            "electric_pump", "electrolytic_separator", "purification_chamber", "crusher", "enrichment_chamber", "energized_smelter",
            "basic_smelting_factory", "advanced_infusing_factory", "elite_purifying_factory", "ultimate_injecting_factory",
            "basic_energy_cube", "basic_fluid_tank", "basic_chemical_tank", "logistical_sorter", "combiner",
            "precision_sawmill", "digital_miner", "fluidic_plenisher", "formulaic_assemblicator", "oredictionificator",
            "laser_amplifier", "laser_tractor_beam", "quantum_entangloporter", "security_desk", "modification_station",
            "isotopic_centrifuge", "nutritional_liquifier", "antiprotonic_nucleosynthesizer", "pigment_extractor",
            "pigment_mixer", "painting_machine", "seismic_vibrator", "teleporter", "dimensional_stabilizer",
            "personal_chest", "personal_barrel", "qio_drive_array", "qio_dashboard", "qio_importer", "qio_exporter", "qio_redstone_adapter");

    static Map<String, BlockPos> place(ServerPlayer player, ServerLevel level, BlockPos origin) {
        Map<String, BlockPos> targets = new LinkedHashMap<>();
        for (int i = 0; i < MACHINES.size(); i++) {
            String id = MACHINES.get(i);
            var pos = origin.offset(4 * (i % 9), 0, 5 * (i / 9));
            var block = BuiltInRegistries.BLOCK.getOptional(Mekanism.rl(id)).orElseThrow();
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            var tile = (TileEntityMekanism) level.getBlockEntity(pos);
            tile.applyComponentsFromItemStack(new ItemStack(block));
            if (tile.hasSecurity()) tile.getSecurity().setOwnerUUID(player.getUUID());
            targets.put(id, pos);
        }
        var start = origin.offset(0, 0, 32);
        new Builders.EvaporationBuilder().build(level, start, false);
        targets.put("thermal_evaporation_controller", start.offset(1, 1, 0));
        targets.put("dynamic_tank", casing(level, start.offset(6, 0, 0), MekanismBlocks.DYNAMIC_TANK.defaultState(), 3));
        var matrix = start.offset(11, 0, 0);
        targets.put("induction_casing", casing(level, matrix, MekanismBlocks.INDUCTION_CASING.defaultState(), 4));
        level.setBlockAndUpdate(matrix.offset(1, 1, 1), MekanismBlocks.BASIC_INDUCTION_CELL.defaultState());
        level.setBlockAndUpdate(matrix.offset(1, 2, 1), MekanismBlocks.BASIC_INDUCTION_PROVIDER.defaultState());
        var boiler = start.offset(16, 0, 0);
        targets.put("boiler_casing", casing(level, boiler, MekanismBlocks.BOILER_CASING.defaultState(), 6));
        level.setBlockAndUpdate(boiler.offset(1, 1, 1), MekanismBlocks.SUPERHEATING_ELEMENT.defaultState());
        level.setBlockAndUpdate(boiler.offset(1, 3, 1), MekanismBlocks.PRESSURE_DISPERSER.defaultState());
        var sps = start.offset(22, 0, 0);
        new Builders.SPSBuilder() {
            void place() { build(level, sps, false); }
        }.place();
        // На передней грани стекло, а в середине нижнего ребра корпус SPS.
        var spsCasing = sps.offset(3, 0, 0);
        if (!level.getBlockState(spsCasing).is(MekanismBlocks.SPS_CASING.defaultState().getBlock())) throw new AssertionError("Нет корпуса SPS");
        targets.put("sps_casing", spsCasing);
        return targets;
    }

    private static BlockPos casing(ServerLevel level, BlockPos start, BlockState casing, int height) {
        for (var pos : BlockPos.betweenClosed(start, start.offset(2, height - 1, 2))) {
            boolean inside = pos.getX() == start.getX() + 1 && pos.getZ() == start.getZ() + 1
                    && pos.getY() > start.getY() && pos.getY() < start.getY() + height - 1;
            level.setBlockAndUpdate(pos, inside ? Blocks.AIR.defaultBlockState() : casing);
        }
        return start.offset(1, 1, 0);
    }

    static void stats(TileEntityMekanism tile, String type) {
        if (tile instanceof TileEntityInductionCasing matrix) {
            var data = matrix.getMultiblock();
            if (data.getStorageCap() <= 0) throw new AssertionError("Пустая ёмкость матрицы");
            if (type.equals("matrix_stats") && (data.getCellCount() != 1 || data.getProviderCount() != 1 || data.getTransferCap() <= 0)) {
                throw new AssertionError("Статистика матрицы не соответствует установленным ячейке и провайдеру");
            }
        } else if (tile instanceof TileEntityBoilerCasing boiler && boiler.getMultiblock().superheatingElements != 1) {
            throw new AssertionError("Не учтён нагреватель котла");
        }
    }

    // Машины без питания. При повторном открытии только читаем фактические данные.
    static void contents(TileEntityMekanism tile, boolean fill) {
        switch (tile) {
            case TileEntityThermalEvaporationController t -> {
                var tank = t.getMultiblock().outputTank;
                var brine = FluidResource.of(BuiltInRegistries.FLUID.getOptional(Mekanism.rl("brine")).orElseThrow());
                if (fill) tank.setContents(brine, 5_000, null);
                if (!tank.resource().equals(brine) || tank.amountAsLong() != 5_000) {
                    throw new AssertionError("Ожидалось 5 вёдер рассола, получено " + tank.amountAsLong() + " " + tank.resource().getFluid());
                }
            }
            case TileEntityChemicalInjectionChamber t -> tank(t, t.chemicalTank, "hydrogen_chloride", fill);
            case TileEntityChemicalDissolutionChamber t -> tank(t, t.injectTank, "sulfuric_acid", fill);
            case TileEntityChemicalWasher t -> tank(t, t.inputTank, "dirty_iron", fill);
            case TileEntityChemicalCrystallizer t -> {
                tank(t, t.inputTank, "clean_iron", fill);
                if (!fill && t.getRecipe(0) == null) throw new AssertionError("Нет рецепта кристаллов железа");
            }
            case TileEntityChemicalInfuser t -> {
                tank(t, t.leftTank, "hydrogen", fill);
                tank(t, t.rightTank, "chlorine", fill);
            }
            case TileEntityPigmentExtractor t -> {
                var wool = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace("red_wool")).orElseThrow();
                if (fill) t.getInputSlot().setContents(ItemResource.of(new ItemStack(wool)), 1, null);
                else if (t.getRecipe(0) == null) throw new AssertionError("Нет рецепта извлечения красного пигмента");
            }
            case TileEntityPigmentMixer t -> {
                tank(t, t.leftInputTank, "blue", fill);
                tank(t, t.rightInputTank, "red", fill);
                if (!fill && t.getRecipe(0) == null) throw new AssertionError("Нет рецепта смешивания пигментов");
            }
            default -> {}
        }
    }

    private static void tank(TileEntityMekanism tile, IChemicalTank tank, String id, boolean fill) {
        var key = ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, Mekanism.rl(id));
        var chemical = ChemicalResource.of(tile.getLevel().registryAccess().getOrThrow(key));
        if (fill) tank.setContents(chemical, 1_000, null);
        if (!tank.resource().equals(chemical) || tank.amountAsLong() != 1_000) {
            throw new AssertionError(id + " — " + tank.asStack());
        }
    }
}
