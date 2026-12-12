package io.github.iddqdexe.sbscore.eyes;

import io.github.iddqdexe.sbscore.SbsCore;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces;
import net.minecraft.world.phys.Vec3;

// Входы — серверные события Minecraft. Выходы — предмет и флаг мира, без /advancement grant.
record TrialChecks(GameTestHelper test, ServerPlayer player, ServerLevel level, BlockPos pos) {
	private void check(String id, int expected) {
		test.assertTrue(EyeTests.count(player, id) == expected, id + ": ожидалось " + expected);
		int score = EyeTests.score(level.getServer(), id);
		test.assertTrue(expected == 0 ? score <= 0 : score == 1, "Неверный счёт " + id);
		if (expected == 1) SbsCore.LOGGER.info("Испытание {} пройдено", id);
	}

	void run() {
		player.snapTo(Vec3.atCenterOf(pos));
		var zombie = EntityTypes.ZOMBIE_VILLAGER.create(level, EntitySpawnReason.COMMAND);
		var villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		CriteriaTriggers.CURED_ZOMBIE_VILLAGER.trigger(player, zombie, villager);
		check("undead_eye", 1);

		var ghast = EntityTypes.GHAST.create(level, EntitySpawnReason.COMMAND);
		var ball = EntityTypes.FIREBALL.create(level, EntitySpawnReason.COMMAND);
		var attack = level.damageSources().playerAttack(player);
		CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, ghast, attack);
		check("nether_eye", 0);
		CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, ghast, level.damageSources().fireball(ball, player));
		check("nether_eye", 1);

		var breeze = EntityTypes.BREEZE.create(level, EntitySpawnReason.COMMAND);
		breeze.snapTo(Vec3.atCenterOf(pos));
		CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, breeze, attack);
		check("cursed_eye", 0);
		// В плоском мире задаём ровно одну секцию структуры на месте моба.
		var chamber = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(BuiltinStructures.TRIAL_CHAMBERS).value();
		var chunk = level.getChunkAt(pos);
		var pieces = new PiecesContainer(List.of(new BuriedTreasurePieces.BuriedTreasurePiece(pos)));
		chunk.setStartForStructure(chamber, new StructureStart(chamber, chunk.getPos(), 0, pieces));
		chunk.addReferenceForStructure(chamber, chunk.getPos().pack());
		CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, breeze, attack);
		check("cursed_eye", 1);

		var snowball = EntityTypes.SNOWBALL.create(level, EntitySpawnReason.COMMAND);
		snowball.snapTo(player.position().add(19, 0, 0));
		CriteriaTriggers.TARGET_BLOCK_HIT.trigger(player, snowball, snowball.position(), 15);
		snowball.snapTo(player.position().add(21, 0, 0));
		CriteriaTriggers.TARGET_BLOCK_HIT.trigger(player, snowball, snowball.position(), 14);
		check("rogue_eye", 0);
		CriteriaTriggers.TARGET_BLOCK_HIT.trigger(player, snowball, snowball.position(), 15);
		check("rogue_eye", 1);

		CriteriaTriggers.CONSTRUCT_BEACON.trigger(player, 0);
		check("old_eye", 0);
		CriteriaTriggers.CONSTRUCT_BEACON.trigger(player, 1);
		check("old_eye", 1);

		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 400));
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400));
		var strength = new PotionContents(Potions.STRONG_STRENGTH);
		CriteriaTriggers.BREWED_POTION.trigger(player, strength);
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400));
		CriteriaTriggers.BREWED_POTION.trigger(player, new PotionContents(Potions.STRENGTH));
		check("witch_eye", 0);
		CriteriaTriggers.BREWED_POTION.trigger(player, strength);
		check("witch_eye", 1);

		var top = pos.atY(160);
		level.setBlockAndUpdate(top, Blocks.CAMPFIRE.defaultBlockState());
		placed(top);
		check("cold_eye", 0);
		level.setBlockAndUpdate(top.below(), Blocks.HAY_BLOCK.defaultBlockState());
		placed(top);
		check("cold_eye", 1);

		var bottom = pos.atY(-40);
		level.setBlockAndUpdate(bottom.below(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
		level.setBlockAndUpdate(bottom, Blocks.LANTERN.defaultBlockState());
		placed(bottom);
		check("lost_eye", 1);

		if (FabricLoader.getInstance().isModLoaded("powah")) {
			var key = ResourceKey.create(Registries.RECIPE, Identifier.parse("powah:crafting/energizing_rod_blazing"));
			var recipe = level.getServer().getRecipeManager().byKey(key).orElseThrow();
			player.triggerRecipeCrafted(recipe, List.of());
			check("cryptic_eye", 1);
		}
		if (FabricLoader.getInstance().isModLoaded("create")) {
			command("setblock ~ ~-2 ~ create:basin");
			command("setblock ~ ~ ~ create:mechanical_mixer");
			placed(pos);
			check("evil_eye", 0);
			command("setblock ~ ~-3 ~ create:blaze_burner[blaze=kindled]");
			placed(pos);
			check("evil_eye", 1);
		}
		if (FabricLoader.getInstance().isModLoaded("oritech")) {
			command("setblock ~ ~1 ~ oritech:centrifuge");
			command("setblock ~ ~ ~ minecraft:cut_copper");
			command("data merge block ~ ~1 ~ {items:[{},{id:'oritech:plastic_sheet'},{}]}");
			placed(pos);
			check("corrupted_eye", 0);
			command("data merge block ~ ~1 ~ {items:[{id:'oritech:raw_biopolymer'},{id:'oritech:plastic_sheet'},{}]}");
			placed(pos);
			check("corrupted_eye", 1);
		}

		command("setblock ~ ~1 ~ mekanism:chemical_crystallizer");
		command("setblock ~ ~ ~ minecraft:iron_block");
		placed(pos);
		check("black_eye", 0);
		command("data merge block ~ ~1 ~ {items:[{container:1b,stored:{type:{id:'mekanism:crystal_iron'},amount:1L}}]}");
		placed(pos);
		check("black_eye", 1);
	}

	private void command(String cmd) {
		EyeTests.command(level.getServer(), "execute positioned " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " run " + cmd);
	}

	private void placed(BlockPos at) {
		CriteriaTriggers.PLACED_BLOCK.trigger(player, at, new ItemStack(level.getBlockState(at).getBlock()));
	}
}
