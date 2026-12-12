package io.github.iddqdexe.sbscore.five;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.MekanismRegistries;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.upgrade.UpgradeIds;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.machine.TileEntityChemicalWasher;
import mekanism.common.tile.machine.TileEntityEnrichmentChamber;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.port.bridge.ChemicalBridge;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.common.content.blocktype.FactoryType.SMELTING;
import static mekanism.common.lib.transmitter.TransmissionType.*;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tier.FactoryTier.BASIC;
import static mekanism.common.tile.component.config.DataType.INPUT;
import static mekanism.common.tile.component.config.DataType.OUTPUT;
import static net.minecraft.core.Direction.*;

public class FiveGameTest {
	private static final BlockPos ORE = new BlockPos(2, 2, 2);
	private static final BlockPos WASH = ORE.east();
	private static final BlockPos INJECT = ORE.east(3);
	private static final BlockPos PURIFY = INJECT.south();
	private static final BlockPos ENRICH = PURIFY.west(2);
	private static final BlockPos SMELT = ENRICH.west();
	private static final Path ADDRESS = Path.of("dust-position.txt");

	private final List<EnergyStorage> consumers = new ArrayList<>();
	private GameTestHelper test;
	private BarrelBlockEntity barrel;

	@GameTest(maxTicks = 12000)
	public void iron(GameTestHelper helper) throws IOException {
		test = helper;
		String mode = System.getProperty("sbs.five.mode");
		if (mode.equals("verify")) {
			test.startSequence().thenExecuteAfter(50, () -> {
				check(true);
				System.out.println("×5 после повторного запуска и остановки линии — 1");
			}).thenSucceed();
			return;
		}
		check(false);
		test.onEachTick(() -> {
			try (var tx = Transaction.openOuter()) {
				for (var port : consumers) port.insert(100_000, tx);
				tx.commit();
			}
		});
		test.setBlock(SMELT.west(), Blocks.BARREL);
		barrel = test.getBlockEntity(SMELT.west(), BarrelBlockEntity.class);
		if (mode.equals("resume")) {
			machine(SMELT, getFactory(BASIC, SMELTING).value(), ITEM, EAST, ITEM, WEST);
			var old = BlockPos.of(Long.parseLong(Files.readString(ADDRESS)));
			test.assertTrue(test.getLevel().getBlockEntity(old) instanceof TileEntityEnrichmentChamber,
					"Обогатитель из сохранённого мира");
			moveDust(ItemStorage.SIDED.find(test.getLevel(), old, WEST), 1);
			test.startSequence().thenWaitUntil(() -> ingots(1)).thenExecute(() -> {
				check(true);
				var board = test.getLevel().getScoreboard();
				test.assertValueEqual(board.getObjective("tlr_tech").getDisplayName().getString(), "Общая цель", "Подмена цели");
				System.out.println("×5 после загрузки — последняя пыль из сохранённого мира, 4 + 1 слиток");
				save();
			}).thenSucceed();
			return;
		}

		boolean checkpoint = mode.equals("save");
		boolean shortage = mode.equals("short");
		if (checkpoint) {
			test.getLevel().getScoreboard().addObjective("tlr_tech", ObjectiveCriteria.DUMMY, Component.literal("Общая цель"),
					ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		machine(SMELT, ENERGIZED_SMELTER.value(), ITEM, EAST, ITEM, WEST);
		var enricher = machine(ENRICH, ENRICHMENT_CHAMBER.value(), ITEM, EAST, ITEM, WEST);
		machine(PURIFY.west(), CRUSHER.value(), ITEM, EAST, ITEM, WEST);
		machine(PURIFY, PURIFICATION_CHAMBER.value(), ITEM, NORTH, ITEM, WEST);
		machine(INJECT, CHEMICAL_INJECTION_CHAMBER.value(), ITEM, WEST, ITEM, SOUTH);
		machine(ORE.east(2), CHEMICAL_CRYSTALLIZER.value(), CHEMICAL, WEST, ITEM, EAST);
		var washer = machine(WASH, CHEMICAL_WASHER.value(), CHEMICAL, WEST, CHEMICAL, EAST);
		side(washer, FLUID, UP, INPUT);
		if (shortage) {
			var registry = test.getLevel().registryAccess();
			var speed = registry.lookupOrThrow(MekanismRegistries.Keys.UPGRADES).getOrThrow(UpgradeIds.SPEED);
			test.assertValueEqual(washer.getComponent().addUpgrades(registry, speed, 8), 8, "Ускорение промывки");
		}
		machine(ORE, CHEMICAL_DISSOLUTION_CHAMBER.value(), ITEM, UP, CHEMICAL, EAST);
		gas(ORE, "sulfuric_acid");
		gas(INJECT, "hydrogen_chloride");
		gas(PURIFY, "oxygen");

		var player = test.makeMockPlayer(GameType.SURVIVAL);
		for (var product : List.of(item("crystal_iron"), item("shard_iron"), item("clump_iron"),
				item("dirty_dust_iron"), item("dust_iron"), Items.IRON_INGOT)) {
			var drop = test.spawnItem(product, ORE.above());
			drop.setItem(new ItemStack(product, 5));
			drop.setNoPickUpDelay();
			drop.playerTouch(player);
			test.assertValueEqual(player.getInventory().countItem(product), 5, "Подбор " + product);
		}
		var sequence = test.startSequence().thenExecuteAfter(30, () -> {
			check(false);
			ingots(0);
			supply(ENRICH, Items.IRON_ORE);
		}).thenWaitUntil(() -> ingots(2)).thenExecute(() -> {
			check(false);
			supply(PURIFY, Items.IRON_ORE);
		}).thenWaitUntil(() -> ingots(5)).thenExecute(() -> {
			check(false);
			supply(INJECT, Items.IRON_ORE);
		}).thenWaitUntil(() -> ingots(9)).thenExecute(() -> {
			check(false);
			System.out.println("×2 + ×3 + ×4 — 9 слитков без зачёта");
			barrel.clearContent();
			if (checkpoint) enricher.getConfig().getConfig(ITEM).setEjecting(false);
			supply(ORE, checkpoint ? Items.IRON_ORE : Items.DEEPSLATE_IRON_ORE);
		}).thenExecuteAfter(300, () -> {
			ingots(0);
			check(false);
			water(shortage ? 4995 : 5000);
		});
		if (shortage) {
			sequence.thenWaitUntil(() -> ingots(4)).thenExecute(() -> {
				check(false);
				test.assertValueEqual(test.getBlockEntity(WASH, TileEntityChemicalWasher.class)
						.inputTank.amountAsLong(), 1L, "Должна остаться одна единица грязной суспензии");
				supply(INJECT, item("crystal_iron"));
			}).thenWaitUntil(() -> ingots(5)).thenExecuteAfter(50, () -> {
				check(false);
				System.out.println("×5 при 999 единицах промывки и подложенном кристалле — 5 слитков без зачёта");
				water(5);
			}).thenWaitUntil(() -> ingots(6)).thenExecute(() -> check(true)).thenSucceed();
		} else if (checkpoint) {
			sequence.thenWaitUntil(() -> {
				int dust = enricher.getInventorySlots().stream().map(slot -> slot.asItemStack())
						.filter(stack -> stack.is(item("dust_iron"))).mapToInt(ItemStack::getCount).sum();
				test.assertValueEqual(dust, 5, "Чистая пыль");
			}).thenExecute(() -> {
				check(false);
				moveDust(ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(ENRICH), WEST), 4);
			}).thenWaitUntil(() -> ingots(4)).thenExecuteAfter(50, () -> {
				check(false);
				save();
				try {
					Files.writeString(ADDRESS, Long.toString(test.absolutePos(ENRICH).asLong()));
				} catch (IOException e) {
					throw test.assertionException(e.toString());
				}
				System.out.println("×5 без зачёта — 4 слитка и 1 пыль, мир записан");
			}).thenSucceed();
		} else {
			sequence.thenWaitUntil(() -> ingots(4)).thenExecute(() -> check(false))
					.thenWaitUntil(() -> ingots(5)).thenExecute(() -> check(true))
					.thenExecuteAfter(80, () -> {
						ingots(5);
						check(true);
						System.out.println("×5 из глубинной железной руды — 5 слитков, #five = 1");
					}).thenSucceed();
		}
	}

	private void check(boolean done) {
		var board = test.getLevel().getScoreboard();
		var objective = board.getObjective("tlr_tech");
		if (objective != null) test.assertTrue(objective.getCriteria() == ObjectiveCriteria.DUMMY, "Критерий tlr_tech");
		var value = objective == null ? null : board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#five"), objective);
		test.assertTrue(done ? value != null && value.value() == 1 : value == null,
				"Ожидался #five " + (done ? "= 1" : "без записи") + " при " + (barrel == null ? 0 : barrel.countItem(Items.IRON_INGOT)) + " слитках");
	}

	private void save() {
		test.getLevel().getServer().saveEverything(true, true, true);
	}

	private void ingots(int expected) {
		test.assertValueEqual(barrel.countItem(Items.IRON_INGOT), expected, "Слитки в бочке");
	}

	private static Item item(String name) {
		return BuiltInRegistries.ITEM.getOptional(Mekanism.rl(name)).orElseThrow();
	}

	private TileEntityConfigurableMachine machine(BlockPos pos, Block block, TransmissionType in, Direction from,
			TransmissionType out, Direction to) {
		test.setBlock(pos, block);
		var tile = test.getBlockEntity(pos, TileEntityConfigurableMachine.class);
		tile.applyComponentsFromItemStack(new ItemStack(block));
		for (var type : List.of(ITEM, FLUID, CHEMICAL)) {
			var config = tile.getConfig().getConfig(type);
			if (config == null) continue;
			config.setEjecting(false);
			for (var dir : Direction.values()) side(tile, type, dir, DataType.NONE);
		}
		side(tile, ENERGY, DOWN, INPUT);
		consumers.add(EnergyStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), DOWN));
		side(tile, in, from, INPUT);
		if (in == ITEM) side(tile, ITEM, UP, INPUT);
		side(tile, out, to, OUTPUT);
		tile.getConfig().getConfig(out).setEjecting(true);
		return tile;
	}

	private void side(TileEntityConfigurableMachine tile, TransmissionType type, Direction direction, DataType mode) {
		var config = tile.getConfig().getConfig(type);
		var side = RelativeSide.fromDirections(tile.getDirection(), direction);
		if (config.setDataType(mode, side)) tile.getConfig().sideChanged(type, side);
	}

	private void gas(BlockPos pos, String name) {
		side(test.getBlockEntity(pos, TileEntityConfigurableMachine.class), CHEMICAL, DOWN, INPUT);
		var level = test.getLevel();
		var port = ChemicalBridge.toFabric(Capabilities.CHEMICAL.block().getCapability(level, test.absolutePos(pos), DOWN));
		var resource = ChemicalResource.of(level.registryAccess().getOrThrow(
				ResourceKey.create(MekanismRegistries.Keys.CHEMICAL, Mekanism.rl(name))));
		test.onEachTick(() -> {
			try (var tx = Transaction.openOuter()) {
				port.insert(resource, 100, tx);
				tx.commit();
			}
		});
	}

	private void water(long mb) {
		try (var tx = Transaction.openOuter()) {
			var water = FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(WASH), UP);
			test.assertValueEqual(water.insert(FluidVariant.of(Fluids.WATER), mb * 81, tx), mb * 81, "Вода");
			tx.commit();
		}
	}

	private void supply(BlockPos pos, Item ore) {
		try (var tx = Transaction.openOuter()) {
			var port = ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(pos), UP);
			test.assertValueEqual(port.insert(ItemVariant.of(ore), 1, tx), 1L, "Подача " + ore);
			tx.commit();
		}
	}

	private void moveDust(Storage<ItemVariant> source, int count) {
		try (var tx = Transaction.openOuter()) {
			var dust = ItemVariant.of(item("dust_iron"));
			var port = ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(SMELT), EAST);
			test.assertValueEqual(source.extract(dust, count, tx), (long) count, "Извлечение пыли");
			test.assertValueEqual(port.insert(dust, count, tx), (long) count, "Подача пыли");
			tx.commit();
		}
	}
}
