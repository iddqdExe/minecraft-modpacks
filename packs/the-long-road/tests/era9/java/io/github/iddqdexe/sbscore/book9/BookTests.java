package io.github.iddqdexe.sbscore.book9;

import dev.nightbeam.corerpg.quests.server.ServerQuests;
import dev.nightbeam.corerpg.quests.server.ServerPacketHandler;
import dev.nightbeam.corerpg.quests.network.Payloads;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.ScoreHolder;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class BookTests {
	private static void run(GameTestHelper h, String command) {
		var server = h.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static ServerPlayer join(GameTestHelper h, String name) {
		var server = h.getLevel().getServer();
		var profile = new GameProfile(UUID.randomUUID(), name);
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var player = new ServerPlayer(server, h.getLevel(), profile, cookie.clientInformation());
		var connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.setPermanentlyInvulnerable(true);
		run(h, "team join sbs_road " + name);
		return player;
	}

	private static boolean done(ServerPlayer player, String id) {
		var q = ServerQuests.get();
		return q.logicOf(player).isCompleted(q.book().quest(id));
	}

	private static void finish(GameTestHelper h, String name, ServerPlayer actor, ServerPlayer partner) {
		var q = ServerQuests.get();
		var key = "e9/" + name;
		for (var p : List.of(actor, partner)) q.engine().recheckAll(p);
		for (var p : List.of(actor, partner)) {
			h.assertTrue(done(p, key), "Общая цель " + key);
			h.assertFalse(q.engine().claim(p, key + "/xp", 0), "Повторная выдача " + key);
		}
	}

	private static int era(GameTestHelper h) {
		var board = h.getLevel().getScoreboard();
		var score = board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#world"), board.getObjective("sbs_core.era"));
		return score == null ? 0 : score.value();
	}

	private static void dragon(GameTestHelper h, ServerPlayer scout, ServerPlayer miner) {
		var q = ServerQuests.get();
		// Требования до Ок проверены в тесте восьмой главы.
		for (var key : List.of("e7/gate", "e8/isles", "e8/gravitite"))
			q.engine().forceComplete(q.teamOf(scout), q.book().quest(key), scout);
		for (String eye : List.of("exotic", "wither", "guardian", "magical", "black", "cold", "corrupted",
				"cryptic", "cursed", "evil", "lost", "nether")) run(h, "scoreboard players set #" + eye + "_eye tlr_eyes 1");
		run(h, "function sbs_core:era_8/watch");
		q.engine().recheckAll(scout);
		h.assertTrue(done(miner, "e8/eyes"), "Ока есть");
		h.assertFalse(done(miner, "e8/gate"), "Ок недостаточно");
		h.assertFalse(q.logicOf(miner).canStart(q.book().quest("e9/islands")), "Острова закрыты");
		h.assertTrue(h.getLevel().getServer().getAdvancements().get(Identifier.parse("true_ending:kill_dragon")) != null,
				"Критерий True Ending загружен");
		var dragon = h.spawn(EntityTypes.ENDER_DRAGON, 2, 2, 2);
		dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
		dragon.hurt(h.getLevel(), dragon.head, scout.damageSources().playerAttack(scout), 1000);
		run(h, "function sbs_core:era_8/watch");
		q.engine().recheckAll(miner);
		h.assertTrue(done(scout, "e8/gate"), "Автоматические врата");
		h.assertValueEqual(era(h), 9, "Врата 8 открыли эпоху 9");
	}

	private static void visit(ServerPlayer player, ServerLevel level, BlockPos pos) {
		level.getChunkAt(pos);
		player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 0, 0, true);
		CriteriaTriggers.LOCATION.trigger(player);
	}

	private static void travel(GameTestHelper h, ServerPlayer scout, ServerPlayer miner) {
		var end = h.getLevel().getServer().getLevel(Level.END);
		visit(scout, end, new BlockPos(0, 85, 0));
		ServerQuests.get().engine().recheckAll(scout);
		h.assertFalse(done(miner, "e9/islands"), "Центральный остров не подходит");
		var pos = campsite(end);
		System.out.println("Книга 9 · лагерь " + pos + " " + end.getBiome(pos));
		visit(scout, end, pos);
		finish(h, "islands", scout, miner);
		finish(h, "survey", scout, miner);
	}

	// Мир GameTest плоский, с одним биомом и без генерации построек. В одном тестовом чанке
	// задаём биом и границы шаблона лагеря для настоящего критерия minecraft:location.
	private static BlockPos campsite(ServerLevel end) {
		var camp = Identifier.parse("stellarity:campsite");
		var registry = end.registryAccess();
		var structure = registry.lookupOrThrow(Registries.STRUCTURE).get(camp).orElseThrow().value();
		var pool = registry.lookupOrThrow(Registries.TEMPLATE_POOL).get(camp).orElseThrow().value();
		var forest = registry.lookupOrThrow(Registries.BIOME).get(Identifier.parse("stellarity:amethyst_forest")).orElseThrow();
		var element = pool.getRandomTemplate(end.getRandom());
		var manager = end.getStructureTemplateManager();
		var pos = new BlockPos(2056, 64, 2056);
		var center = element.getBoundingBox(manager, BlockPos.ZERO, Rotation.NONE).getCenter();
		var origin = pos.subtract(center);
		var bounds = element.getBoundingBox(manager, origin, Rotation.NONE);
		var piece = new PoolElementStructurePiece(manager, element, origin, 0, Rotation.NONE, bounds, LiquidSettings.IGNORE_WATERLOGGING);
		var start = new StructureStart(structure, ChunkPos.containing(pos), 0, new PiecesContainer(List.of(piece)));
		var chunk = end.getChunkAt(pos);
		chunk.fillBiomesFromNoise((x, y, z) -> forest);
		end.structureManager().setStartForStructure(structure, start, chunk);
		end.structureManager().addReferenceForStructure(structure, start.getChunkPos().pack(), chunk);
		return pos;
	}

	private static ItemStack item(String name) {
		return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse(name)).orElseThrow().value());
	}

	private static void collect(ServerPlayer player, ItemStack stack) {
		player.addItem(stack.copy());
		player.inventoryMenu.broadcastChanges();
	}

	private static ItemStack smith(GameTestHelper h, ServerPlayer player, ItemStack template, ItemStack base, ItemStack addition) {
		var level = player.level();
		var table = h.absolutePos(new BlockPos(6, 1, 6));
		level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
		var menu = new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(level, table));
		var inputs = List.of(template, base, addition);
		for (int i = 0; i < inputs.size(); i++) {
			h.assertTrue(menu.getSlot(i).mayPlace(inputs.get(i)), "Кузнечный стол принимает " + inputs.get(i));
			menu.getSlot(i).set(inputs.get(i).copy());
		}
		var slot = menu.getSlot(3);
		h.assertTrue(slot.mayPickup(player), "Можно забрать " + slot.getItem());
		var result = slot.remove(1);
		slot.onTake(player, result);
		System.out.println("Книга 9 · " + inputs + " → " + result);
		return result;
	}

	private static void forge(GameTestHelper h, ServerPlayer miner, ServerPlayer scout) {
		// Начальная ступень инструментов шахтёра. Незеритовую кирку делаем через меню Smithing.
		run(h, "advancement grant Miner only smithing_progression:tiers/tools/diamond");
		var pick = smith(h, miner, item("smithing_progression:netherite_pickaxe_template"),
				new ItemStack(Items.DIAMOND_PICKAXE), item("smithing_progression:netherforged_core"));
		h.assertTrue(pick.is(Items.NETHERITE_PICKAXE), "Незеритовая кирка");
		var level = miner.level();
		var pos = h.absolutePos(new BlockPos(32, 4, 32));
		var ore = BuiltInRegistries.BLOCK.getValue(Identifier.parse("enderitemod:enderite_ore"));
		level.setBlockAndUpdate(pos, ore.defaultBlockState());
		level.explode(null, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5, 4, Level.ExplosionInteraction.TNT);
		h.assertTrue(level.getBlockState(pos).is(BuiltInRegistries.BLOCK.getValue(
				Identifier.parse("enderitemod:cracked_enderite_ore"))), "Взрыв расколол руду");
		miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
		h.assertTrue(miner.gameMode.destroyBlock(pos), "Добыча киркой после открытия ступени");
		var drop = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0)).getFirst().getItem();
		collect(miner, drop);
		finish(h, "ore", miner, scout);
		var recipes = level.getServer().getRecipeManager();
		var input = new SingleRecipeInput(drop);
		h.assertTrue(recipes.getRecipeFor(RecipeType.SMELTING, input, level).isEmpty(), "Обычная печь не подходит");
		var scrap = recipes.getRecipeFor(RecipeType.BLASTING, input, level).orElseThrow().value().assemble(input);
		collect(scout, scrap);
		finish(h, "scrap", scout, miner);

		var diamond = new ItemStack(Items.DIAMOND);
		var craft = CraftingInput.of(3, 3, List.of(scrap, diamond, scrap, diamond, ItemStack.EMPTY, diamond, scrap, diamond, scrap));
		var ingot = recipes.getRecipeFor(RecipeType.CRAFTING, craft, level).orElseThrow().value().assemble(craft);
		collect(miner, ingot);
		finish(h, "ingot", miner, scout);

		ServerQuests.get().engine().recheckAll(miner);
		h.assertFalse(done(miner, "e9/upgrade"), "Слиток не заменяет улучшение");
		var end = scout.level();
		var params = new LootParams.Builder(end).withParameter(LootContextParams.ORIGIN, scout.position())
				.create(LootContextParamSets.CHEST);
		var treasure = end.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.END_CITY_TREASURE);
		var template = item("enderitemod:enderite_upgrade_smithing_template").getItem();
		var sample = ItemStack.EMPTY;
		int hits = 0;
		for (int i = 1; i <= 32; i++) {
			for (var stack : treasure.getRandomItems(params, i * 16807L)) {
				if (stack.is(template)) {
					sample = stack;
					hits++;
				}
			}
		}
		h.assertTrue(hits > 0 && hits < 32, "Шаблон встречается, но не гарантирован");
		var q = ServerQuests.get();
		// В плоском мире нет сгенерированного города. Шаблон проверен на настоящей таблице добычи.
		q.engine().forceComplete(q.teamOf(scout), q.book().quest("e9/city"), scout);
		collect(scout, sample);
		finish(h, "template", scout, miner);
		run(h, "advancement grant Miner only smithing_progression:tiers/armor/netherite");
		collect(miner, new ItemStack(Items.NETHERITE_CHESTPLATE));
		collect(miner, new ItemStack(Items.NETHERITE_LEGGINGS));
		finish(h, "base", miner, scout);
		var upgraded = smith(h, miner, sample, pick, ingot);
		h.assertTrue(upgraded.is(item("enderitemod:enderite_pickaxe").getItem()), "Эндеритовая кирка");
		collect(miner, upgraded);
		q.engine().recheckAll(miner);
		h.assertFalse(done(miner, "e9/upgrade"), "Кирка не заменяет нагрудник");
		collect(miner, smith(h, miner, sample, new ItemStack(Items.NETHERITE_CHESTPLATE), ingot));
		finish(h, "upgrade", miner, scout);
		h.assertFalse(done(scout, "e9/finish"), "Нужны поножи");
		collect(miner, smith(h, miner, sample, new ItemStack(Items.NETHERITE_LEGGINGS), ingot));
		finish(h, "greaves", miner, scout);
		finish(h, "finish", scout, miner);
		h.assertFalse(done(miner, "e9/full"), "Шлем и ботинки остаются веткой");
		h.assertValueEqual(era(h), 9, "Книга заканчивается в девятой эпохе");
	}

	@GameTest
	public void chapter(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var profile = System.getProperty("book9.profile", "full");
		var active = profile.equals("full");
		var q = ServerQuests.get();
		for (String name : List.of("islands", "survey", "ore", "upgrade")) {
			var key = Identifier.parse("sbs_core:era_9/" + name);
			h.assertValueEqual(server.getAdvancements().get(key) != null, active, "Условная отметка " + name);
		}
		if (active) {
			h.assertValueEqual(q.book().chapter("era_9").quests.size(), 16, "Финальная глава");
			var scout = join(h, "Scout");
			var miner = join(h, "Miner");
			ServerPacketHandler.teamAction(new Payloads.TeamAction("create", "End"), scout);
			ServerPacketHandler.teamAction(new Payloads.TeamAction("invite", "Miner"), scout);
			ServerPacketHandler.teamAction(new Payloads.TeamAction("accept", q.teamOf(scout).id().toString()), miner);
			h.assertTrue(q.teamOf(scout).id().equals(q.teamOf(miner).id()), "Общая партия");
			dragon(h, scout, miner);
			travel(h, scout, miner);
			forge(h, miner, scout);
			server.getPlayerList().remove(scout);
			server.getPlayerList().remove(miner);
		}
		System.out.println("Книга 9 · " + profile + " · проверка пройдена");
		h.succeed();
	}
}
