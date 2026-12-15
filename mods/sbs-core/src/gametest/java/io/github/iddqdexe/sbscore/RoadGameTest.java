package io.github.iddqdexe.sbscore;

import com.mojang.authlib.GameProfile;
import io.github.iddqdexe.sbscore.block.SbsBlockTags;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class RoadGameTest {
	private static final BlockPos POS = new BlockPos(1, 2, 1);

	@GameTest
	public void equipment(GameTestHelper h) {
		checkPick(h, Items.STONE_PICKAXE, 79, 2.4F);
		checkPick(h, Items.COPPER_PICKAXE, 133, 3.5F);
		checkPick(h, Items.IRON_PICKAXE, 250, 6F);
		if (Boolean.getBoolean("sbs.test.smithing")) {
			checkPick(h, flintVersion(Items.STONE_PICKAXE), 30, 1F);
			var dresser = BuiltInRegistries.ITEM.getValue(Identifier.parse("smithing_progression:flint_grind_wheel_dresser"));
			h.assertValueEqual(new ItemStack(dresser).getMaxDamage(), 84, "Кремнёвая правка круга");
		}
		h.assertValueEqual(new ItemStack(Items.LEATHER_HELMET).getMaxDamage(), 28, "Кожа");
		h.assertValueEqual(new ItemStack(Items.CHAINMAIL_BOOTS).getMaxDamage(), 166, "Кольчуга");
		h.assertValueEqual(new ItemStack(Items.COPPER_CHESTPLATE).getMaxDamage(), 123, "Медь");
		h.assertValueEqual(new ItemStack(Items.IRON_LEGGINGS).getMaxDamage(), 225, "Железо");
		h.succeed();
	}

	private static void checkPick(GameTestHelper h, Item item, int durability, float speed) {
		var stack = new ItemStack(item);
		h.assertValueEqual(stack.getMaxDamage(), durability, item + " прочность");
		var tool = stack.get(DataComponents.TOOL);
		h.assertValueEqual(tool.getMiningSpeed(Blocks.STONE.defaultBlockState()), speed, item + " скорость");
		h.assertFalse(tool.isCorrectForDrops(Blocks.OBSIDIAN.defaultBlockState()), "Ступень добычи " + item);
	}

	@GameTest
	public void logs(GameTestHelper h) {
		check(h, Items.STONE_AXE, Items.IRON_PICKAXE, Blocks.OAK_LOG, Blocks.STRIPPED_BIRCH_LOG,
				Blocks.SPRUCE_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.CRIMSON_STEM, Blocks.WARPED_HYPHAE);
	}

	@GameTest
	public void ground(GameTestHelper h) {
		check(h, Items.STONE_SHOVEL, Items.IRON_AXE, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT,
				Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.FARMLAND, Blocks.DIRT_PATH,
				Blocks.MUD, Blocks.SOUL_SOIL, Blocks.MUDDY_MANGROVE_ROOTS);
	}

	@GameTest
	public void sediments(GameTestHelper h) {
		check(h, Items.COPPER_SHOVEL, Items.DIAMOND_PICKAXE, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL,
				Blocks.CLAY, Blocks.SUSPICIOUS_GRAVEL, Blocks.SUSPICIOUS_SAND, Blocks.SOUL_SAND);
	}

	@GameTest
	public void rockAndOres(GameTestHelper h) {
		check(h, Items.STONE_PICKAXE, Items.IRON_SHOVEL, Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE,
				Blocks.CALCITE, Blocks.TUFF, Blocks.SANDSTONE, Blocks.BASALT, Blocks.NETHERRACK, Blocks.END_STONE,
				Blocks.ICE, Blocks.BLUE_ICE, Blocks.OBSIDIAN, Blocks.COAL_ORE, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
				Blocks.ANCIENT_DEBRIS, Blocks.CINNABAR, Blocks.POTENT_SULFUR, Blocks.SULFUR_SPIKE);
	}

	@GameTest
	public void matchingTools(GameTestHelper h) {
		var tools = List.of(Items.DIAMOND_AXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL).stream()
				.map(ItemStack::new).map(stack -> stack.get(DataComponents.TOOL)).toList();
		for (var block : BuiltInRegistries.BLOCK) {
			var state = block.defaultBlockState();
			if (state.is(SbsBlockTags.REQUIRES_TOOL)) {
				h.assertTrue(tools.stream().anyMatch(tool -> tool.getMiningSpeed(state) > 1 || tool.isCorrectForDrops(state)),
						"Нет подходящего инструмента для " + block);
			}
		}
		h.succeed();
	}

	@GameTest
	public void toolHints(GameTestHelper h) {
		var level = h.getLevel();
		class Tester extends ServerPlayer {
			int hints;

			Tester(GameProfile profile) {
				super(level.getServer(), level, profile, CommonListenerCookie.createInitial(profile, false).clientInformation());
			}

			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}

			@Override
			public void sendOverlayMessage(Component message) {
				hints++;
			}
		}
		for (int i = 0; i < 2; i++) {
			var player = new Tester(new GameProfile(UUID.randomUUID(), "Miner" + i));
			for (var block : List.of(Blocks.DIRT, Blocks.OAK_LOG, Blocks.STONE)) {
				block.defaultBlockState().getDestroyProgress(player, level, h.absolutePos(POS));
			}
			h.assertValueEqual(player.hints, 1, "Отдельная пауза для каждого игрока");
		}
		h.succeed();
	}

	@GameTest
	public void moddedOres(GameTestHelper h) {
		if (FabricLoader.getInstance().isModLoaded("mekanism")) {
			var machine = BuiltInRegistries.BLOCK.get(Identifier.parse("mekanism:metallurgic_infuser")).orElseThrow().value();
			h.assertFalse(machine.defaultBlockState().is(SbsBlockTags.REQUIRES_TOOL), "Машина в теге природных блоков");
			var ore = BuiltInRegistries.BLOCK.get(Identifier.parse("mekanism:osmium_ore")).orElseThrow().value();
			check(h, Items.STONE_PICKAXE, Items.STONE_AXE, ore);
		} else {
			h.succeed();
		}
	}

	private static Item flintVersion(Item item) {
		var path = BuiltInRegistries.ITEM.getKey(item).getPath();
		var id = Identifier.parse("smithing_progression:flint_" + path.substring(path.lastIndexOf('_') + 1));
		return BuiltInRegistries.ITEM.get(id).orElseThrow().value();
	}

	private static void check(GameTestHelper h, Item right, Item wrong, Block... blocks) {
		var player = h.makeMockPlayer(GameType.SURVIVAL);
		var creative = h.makeMockPlayer(GameType.CREATIVE);
		// В начале игры Smithing сам запрещает ещё не открытые ступени.
		if (Boolean.getBoolean("sbs.test.smithing")) {
			right = flintVersion(right);
			wrong = flintVersion(wrong);
		}
		for (var block : blocks) {
			var state = block.defaultBlockState();
			var pos = h.absolutePos(POS);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(right));
			for (var stack : List.of(ItemStack.EMPTY, new ItemStack(wrong), new ItemStack(Items.STICK))) {
				player.setItemInHand(InteractionHand.MAIN_HAND, stack);
				h.assertValueEqual(state.getDestroyProgress(player, h.getLevel(), pos), 0F, block + " / " + stack);
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(right));
			h.assertTrue(state.getDestroyProgress(player, h.getLevel(), pos) > 0, block + " / " + right);
			h.assertTrue(state.getDestroyProgress(creative, h.getLevel(), pos) > 0, "Креатив " + block);
		}
		h.succeed();
	}

	@GameTest
	public void bareHands(GameTestHelper h) {
		var player = h.makeMockPlayer(GameType.SURVIVAL);
		h.assertValueEqual(FabricLoader.getInstance().isModLoaded("primity"), Boolean.getBoolean("sbs.test.primity"), "Primity");
		for (String id : List.of("short_grass", "tall_grass", "oak_leaves", "snow", "glass", "chest",
				"primity:loose_flint", "primity:loose_stick")) {
			if (id.startsWith("primity:") && !Boolean.getBoolean("sbs.test.primity")) continue;
			var state = BuiltInRegistries.BLOCK.get(Identifier.parse(id)).orElseThrow().value().defaultBlockState();
			h.assertTrue(state.getDestroyProgress(player, h.getLevel(), h.absolutePos(POS)) > 0, id);
		}
		h.succeed();
	}

	@GameTest
	@SuppressWarnings("removal")
	public void knapping(GameTestHelper h) {
		if (Boolean.getBoolean("sbs.test.primity") && Boolean.getBoolean("sbs.test.smithing")) {
			var level = h.getLevel();
			var player = h.makeMockServerPlayerInLevel();
			try {
				var pos = h.absolutePos(POS);
				player.setPos(Vec3.atCenterOf(pos.above(2)));
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 8));
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FLINT));
				var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
				player.setShiftKeyDown(true);
				for (var block : List.of(Blocks.DIRT, Blocks.STONE, Blocks.COBBLESTONE)) {
					h.setBlock(POS, block);
					player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
					h.assertTrue(level.getBlockState(pos.above()).isAir(), "Primity положил кремень при Shift");
					h.assertValueEqual(player.containerMenu instanceof com.adio501.unbreakablesmithing.KnappingMenu,
							block != Blocks.DIRT, "Окно колки на " + block);
					player.closeContainer();
				}
				player.setShiftKeyDown(false);
				player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
				h.assertTrue(level.getBlockState(pos.above()).is(BuiltInRegistries.BLOCK
						.get(Identifier.parse("primity:loose_flint")).orElseThrow().value()), "Без Shift кремень должен лежать");
			} finally {
				level.getServer().getPlayerList().remove(player);
			}
		}
		h.succeed();
	}

	@GameTest
	public void furnaces(GameTestHelper h) {
		var level = h.getLevel();
		var pos = h.absolutePos(POS);
		for (var block : List.of(Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER)) {
			h.setBlock(POS, block);
			var furnace = h.getBlockEntity(POS, AbstractFurnaceBlockEntity.class);
			var recipes = level.getServer().getRecipeManager();
			var gold = new SingleRecipeInput(new ItemStack(Items.RAW_GOLD));
			var recipe = block == Blocks.FURNACE ? recipes.getRecipeFor(RecipeType.SMELTING, gold, level).orElseThrow()
					: block == Blocks.BLAST_FURNACE ? recipes.getRecipeFor(RecipeType.BLASTING, gold, level).orElseThrow()
					: recipes.getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(new ItemStack(Items.BEEF)), level).orElseThrow();
			for (int i = 0; i < 10; i++) furnace.setRecipeUsed(recipe);
			h.assertTrue(furnace.getRecipesToAwardAndPopExperience(level, Vec3.atCenterOf(pos)).contains(recipe),
					"Пропал рецепт " + block);
			h.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos)).isEmpty(), "Выпал опыт " + block);
		}
		h.succeed();
	}
}
