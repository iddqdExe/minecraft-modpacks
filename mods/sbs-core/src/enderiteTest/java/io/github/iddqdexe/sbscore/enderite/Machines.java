package io.github.iddqdexe.sbscore.enderite;

import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessing;
import com.zurrtum.create.foundation.recipe.CreateSingleStackRollableRecipe;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.tile.machine.TileEntityEnergizedSmelter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.scores.ScoreHolder;
import rearth.oritech.block.base.block.MultiblockMachine;
import rearth.oritech.block.entity.processing.PoweredFurnaceBlockEntity;
import rearth.oritech.init.BlockContent;
import rearth.oritech.init.recipes.OritechRecipe;

final class Machines {
	static final Item ORE = item("cracked_enderite_ore");
	static final Item SCRAP = item("enderite_scrap");
	private final GameTestHelper h;
	private final ServerLevel level;
	private final BlastFurnaceBlockEntity furnace;
	private final TransportedItemStack belt;
	private final ItemEntity loose;

	private static Item item(String name) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.parse("enderitemod:" + name)).orElseThrow();
	}

	Machines(GameTestHelper h, Item input) {
		this.h = h;
		level = h.getLevel();
		var pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, Blocks.BLAST_FURNACE);
		furnace = h.getBlockEntity(pos, BlastFurnaceBlockEntity.class);
		furnace.clearContent();
		var left = HopperBlockEntity.addItem(null, furnace, new ItemStack(input), Direction.UP);
		h.assertTrue(left.isEmpty() && furnace.getItem(0).is(input), "Подача через верхнюю грань");
		// В сборке Ignity разрешает автоматический розжиг стержнем ифрита.
		furnace.setItem(1, new ItemStack(Items.BLAZE_ROD));
		belt = new TransportedItemStack(new ItemStack(input, 3));
		loose = new ItemEntity(level, 0, 0, 0, new ItemStack(input, 2));
	}

	void inspect(ServerPlayer player) {
		var menu = furnace.createMenu(1, player.getInventory(), player);
		menu.broadcastChanges();
		menu.broadcastChanges();
	}

	void run(boolean open, Item output) {
		var fan = AllFanProcessingTypes.BLASTING;
		var result = FanProcessing.applyProcessing(belt, level, fan);
		for (int i = 0; i < 500; i++) {
			AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
			if (result.doesNothing()) result = FanProcessing.applyProcessing(belt, level, fan);
			if (loose.isAlive() && !loose.getItem().is(output) && FanProcessing.canProcess(loose, fan)) {
				FanProcessing.applyProcessing(loose, fan);
			}
		}
		var fuel = furnace.getItem(1);
		var product = furnace.getItem(2);
		System.out.printf("Эндерит, открыто=%s, домна=%s + %s -> %s, лента=%s, предмет=%s, жив=%s%n",
				open, furnace.getItem(0), fuel, product, result.doesNothing() ? "без изменений" :
						result.getOutputs().stream().map(t -> t.stack).toList(), loose.getItem(), loose.isAlive());
		if (open) {
			h.assertTrue(furnace.getItem(0).isEmpty() && product.is(output) && product.getCount() == 1, "Домна не запустилась");
			h.assertTrue(!result.doesNothing() && result.getOutputs().size() == 1
					&& result.getOutputs().getFirst().stack.is(output)
					&& result.getOutputs().getFirst().stack.getCount() == 3, "Лента Create не запустилась");
			h.assertTrue(loose.isAlive() && loose.getItem().is(output) && loose.getItem().getCount() == 2, "Предмет под вентилятором");
		} else {
			h.assertFalse(fan.canProcess(belt.stack, level), "Create считает руду горючей");
			h.assertTrue(fan.process(belt.stack, level) == null, "При отказе Create должен сохранить стек");
			h.assertTrue(fuel.is(Items.BLAZE_ROD) && furnace.getItem(0).is(ORE) && product.isEmpty(), "Домна израсходовала руду или топливо");
			h.assertTrue(result.doesNothing() && belt.stack.is(ORE) && belt.stack.getCount() == 3, "Лента Create переработала или сожгла руду");
			h.assertTrue(loose.isAlive() && loose.getItem().is(ORE) && loose.getItem().getCount() == 2, "Потерян предмет под вентилятором");
		}
		if (open) h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
	}

	// После проверки холодного старта переключаем флаг вручную на той же, уже разогретой домне.
	static void hotFurnace(GameTestHelper h, boolean partial) {
		var line = new Machines(h, Items.RAW_IRON);
		var furnace = line.furnace;
		var level = h.getLevel();
		for (int i = 0; i < 150; i++) {
			AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
		}
		h.assertTrue(furnace.removeItem(2, 1).is(Items.IRON_INGOT), "Проверка горячей домны");
		if (partial) {
			// Контрольное время на стенде без ограничения, #dragon отсутствует.
			furnace.setItem(0, new ItemStack(ORE));
		} else {
			var board = level.getScoreboard();
			var dragon = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#dragon"), board.getObjective("sbs_core.era"));
			dragon.set(2);
			furnace.setItem(0, new ItemStack(ORE));
			for (int i = 0; i < 10; i++) {
				AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
			}
			h.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.BLASTING, new SingleRecipeInput(furnace.getItem(0)), level).isEmpty(),
					"Значение 2 не равно победе");
			dragon.set(1);
		}
		int ticks = 0;
		while (furnace.getItem(2).isEmpty() && ticks < 500) {
			AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
			ticks++;
		}
		System.out.println("Эндерит, горячая домна, тиков " + ticks);
		h.assertTrue(furnace.getItem(2).is(SCRAP), "Домна не запустилась без нового топлива");
		// В 26.3 minecraft:block/fast_cooking удваивает скорость домны для этого топлива.
		h.assertValueEqual(ticks, 200, "Рецепт на 400 тиков в домне с множителем 2");
	}

	static void adapters(GameTestHelper h) {
		var level = h.getLevel();
		var electric = new BlockPos(2, 1, 1);
		var powered = new BlockPos(3, 1, 1);
		h.setBlock(electric, BuiltInRegistries.BLOCK.getOptional(Identifier.parse("mekanism:energized_smelter")).orElseThrow());
		var mek = h.getBlockEntity(electric, TileEntityEnergizedSmelter.class);
		h.setBlock(powered, BlockContent.POWERED_FURNACE.get().defaultBlockState().setValue(MultiblockMachine.ASSEMBLED, true));
		var ori = h.getBlockEntity(powered, PoweredFurnaceBlockEntity.class);
		for (var input : new Item[]{Items.RAW_IRON, ORE, item("enderite_ore")}) {
			var stack = new ItemStack(input);
			boolean iron = input == Items.RAW_IRON;
			h.assertValueEqual(level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent(),
					iron, "Обычная плавка " + input);
			h.assertValueEqual(mek.findFirstRecipe(stack) != null, iron, "Mekanism " + input);
			ori.inventory.getStacks().set(0, stack);
			ori.setChanged();
			ori.serverTick(level, ori.getBlockPos(), ori.getBlockState(), ori);
			h.assertValueEqual(!ori.getCurrentRecipe().isEmpty(), iron, "Oritech " + input);
			if (!iron) {
				h.assertFalse(MekanismRecipeType.CRUSHING.getInputCache().containsInput(level, stack)
						|| MekanismRecipeType.ENRICHING.getInputCache().containsInput(level, stack)
						|| MekanismRecipeType.PURIFYING.getInputCache().containsInputA(level, stack)
						|| MekanismRecipeType.INJECTING.getInputCache().containsInputA(level, stack)
						|| MekanismRecipeType.DISSOLUTION.getInputCache().containsInputA(level, stack), "Обход через Mekanism");
				// После разрешения тегов проверяем и многокомпонентные входы Oritech.
				var single = new SingleRecipeInput(stack);
				for (var holder : level.recipeAccess().getRecipes()) {
					if (holder.value() instanceof OritechRecipe recipe && recipe.itemInputs().stream().anyMatch(i -> i.test(stack))
							|| holder.value() instanceof CreateSingleStackRollableRecipe rolling && rolling.matches(single, level)) {
						h.fail("Обход через " + holder.id());
					}
				}
			}
		}
		h.setBlock(electric, Blocks.AIR);
		h.setBlock(powered, Blocks.AIR);
	}
}
