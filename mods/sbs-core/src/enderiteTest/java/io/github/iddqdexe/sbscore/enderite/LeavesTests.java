package io.github.iddqdexe.sbscore.enderite;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class LeavesTests {
	@GameTest
	@SuppressWarnings("removal")
	public void harvest(GameTestHelper h) {
		var player = h.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		var level = h.getLevel();
		var pos = h.absolutePos(new BlockPos(2, 2, 2));
		var missing = new ArrayList<String>();
		var singular = TagKey.create(Registries.ITEM, Identifier.parse("c:tools/shear"));
		var plural = TagKey.create(Registries.ITEM, Identifier.parse("c:tools/shears"));
		var leaves = BuiltInRegistries.BLOCK.keySet().stream()
				.filter(id -> id.getNamespace().equals("aether_ii") && id.getPath().endsWith("_leaves"))
				.sorted().toList();
		h.assertValueEqual(leaves.size(), 20, "Листва Aether II");
		var blocks = new ArrayList<>(leaves);
		BuiltInRegistries.BLOCK.keySet().stream()
				.filter(id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith("_leaves"))
				.sorted().forEach(blocks::add);
		h.assertTrue(blocks.contains(Identifier.parse("minecraft:oak_leaves")), "Нет ванильного контроля");
		for (String name : List.of("minecraft:shears", "enderitemod:enderite_shears", "aether_ii:zanite_shears",
				"minecraft:iron_axe", "minecraft:air", "minecraft:diamond_axe")) {
			var item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(name)).orElseThrow();
			var stack = item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
			boolean silk = item == Items.DIAMOND_AXE;
			if (silk) stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			System.out.printf("LEAVES %s shear=%s shears=%s%n", name, stack.is(singular), stack.is(plural));
			for (var id : blocks) {
				var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
				level.setBlockAndUpdate(pos, block.defaultBlockState());
				h.assertTrue(player.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "Не сломан " + id);
				var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
				var result = drops.stream().map(ItemEntity::getItem).toList();
				int count = result.stream().filter(s -> s.is(block.asItem())).mapToInt(ItemStack::getCount).sum();
				System.out.printf("DROP %s %s count=%d %s%n", name, id, count, result);
				boolean aether = id.getNamespace().equals("aether_ii");
				boolean shears = name.endsWith("shears");
				// В оригинале undergrowth требует шёлкового касания, остальные 19 принимают ножницы.
				boolean expected = silk || (shears && !id.getPath().equals("undergrowth_leaves"));
				if ((aether || !name.equals("aether_ii:zanite_shears")) && count != (expected ? 1 : 0)) {
					missing.add(name + " / " + id);
				}
				drops.forEach(ItemEntity::discard);
			}
		}
		level.getServer().getPlayerList().remove(player);
		h.assertTrue(missing.isEmpty(), "Расхождения в добыче " + missing);
		h.succeed();
	}
}
