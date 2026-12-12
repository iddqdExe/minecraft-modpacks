package io.github.iddqdexe.sbscore.enderite;

import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessing;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.tile.machine.TileEntityEnergizedSmelter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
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
import rearth.oritech.block.base.block.MultiblockMachine;
import rearth.oritech.block.entity.processing.PoweredFurnaceBlockEntity;
import rearth.oritech.init.BlockContent;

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
			h.assertTrue(fuel.is(Items.BLAZE_ROD) && furnace.getItem(0).is(ORE) && product.isEmpty(), "Домна израсходовала руду или топливо");
			h.assertTrue(result.doesNothing() && belt.stack.is(ORE) && belt.stack.getCount() == 3, "Лента Create переработала или сожгла руду");
			h.assertTrue(loose.isAlive() && loose.getItem().is(ORE) && loose.getItem().getCount() == 2, "Потерян предмет под вентилятором");
		}
		if (open) h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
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
						|| MekanismRecipeType.ENRICHING.getInputCache().containsInput(level, stack), "Обход через дробление или обогащение");
			}
		}
		h.setBlock(electric, Blocks.AIR);
		h.setBlock(powered, Blocks.AIR);
	}
}
