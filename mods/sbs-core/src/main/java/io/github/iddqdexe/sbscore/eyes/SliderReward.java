package io.github.iddqdexe.sbscore.eyes;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;

/** Разовая награда за босса. Запись принадлежит миру и переходит из предмета в блок. */
public final class SliderReward {
	private static final Identifier HOLY_ISLES = Identifier.parse("aether_ii:aether_holy_isles");
	private static final Identifier SLIDER = Identifier.parse("aether_ii:slider");
	private static final String VICTORY = "sbs_core:slider_victory";
	private static final AttachmentType<List<String>> OUTSTANDING = AttachmentRegistry.createPersistent(
			Identifier.parse("sbs_core:slider_rewards"), Codec.STRING.listOf());
	private static final AttachmentType<Boolean> PLACED = AttachmentRegistry.createPersistent(
			Identifier.parse(VICTORY), Codec.BOOL);

	private SliderReward() {}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(SliderReward::onDeath);
	}

	private static void onDeath(LivingEntity boss, DamageSource source) {
		if (!(boss.level() instanceof ServerLevel level) || !level.dimension().identifier().equals(HOLY_ISLES)
				|| !SLIDER.equals(BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()))
				|| !(source.getEntity() instanceof ServerPlayer player) || player.level() != level
				|| player.isCreative() || player.isSpectator() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| !EyeRule.enabled(level) || !inBossRoom(boss, player)) return;

		var stack = issue(level, boss.getUUID().toString());
		if (stack.isEmpty()) return;
		if (!player.getInventory().add(stack)) player.spawnAtLocation(level, stack);
		if (!EyeRule.unlocked(level, EyeRule.REQUIRED)) {
			var board = level.getServer().getScoreboard();
			board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + EyeRule.REQUIRED.getPath()),
					board.getObjective(EyeRule.OBJECTIVE)).set(1);
			level.getServer().getPlayerList().broadcastSystemMessage(
					Component.translatable("hint.sbs_core.slider_won", EyeRule.name(EyeRule.REQUIRED)), false);
		}
	}

	static ItemStack issue(ServerLevel level, String id) {
		var world = level.getServer().overworld();
		var rewards = new ArrayList<>(world.getAttachedOrElse(OUTSTANDING, List.of()));
		if (rewards.contains(id)) return ItemStack.EMPTY;
		var stack = new ItemStack(BuiltInRegistries.ITEM.get(EyeRule.REQUIRED).orElseThrow().value());
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(VICTORY, id));
		rewards.add(id);
		world.setAttached(OUTSTANDING, List.copyOf(rewards));
		return stack;
	}

	// BossRoomProcessor проставляет Dungeon при генерации комнаты. Читаем формат
	// сохранения Nitrogen при пробуждении и смерти, без зависимости от классов порта.
	static AABB roomBounds(LivingEntity boss) {
		var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, boss.registryAccess());
		boss.saveWithoutId(output);
		// Флаг BossFight выставляется только после несмертельного первого удара.
		var dungeon = output.buildResult().getCompound("Dungeon").orElse(null);
		if (dungeon == null) return null;
		var min = dungeon.read("min_bounds", Vec3.CODEC).orElse(null);
		var max = dungeon.read("max_bounds", Vec3.CODEC).orElse(null);
		return min == null || max == null ? null : new AABB(min, max);
	}

	private static boolean inBossRoom(LivingEntity boss, ServerPlayer player) {
		var room = roomBounds(boss);
		return room != null && room.contains(boss.position()) && room.contains(player.position());
	}

	private static String victory(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(VICTORY, "");
	}

	public static boolean valid(ServerLevel level, ItemStack stack) {
		return level.getServer().overworld().getAttachedOrElse(OUTSTANDING, List.of()).contains(victory(stack));
	}

	static boolean revoke(ServerLevel level, String id) {
		var world = level.getServer().overworld();
		var rewards = new ArrayList<>(world.getAttachedOrElse(OUTSTANDING, List.of()));
		if (!rewards.remove(id)) return false;
		world.setAttached(OUTSTANDING, List.copyOf(rewards));
		return true;
	}

	public static void place(ServerLevel level, ItemStack stack, BlockEntity frame) {
		if (!revoke(level, victory(stack))) return;
		frame.setAttached(PLACED, true);
		frame.setChanged();
	}

	public static boolean placed(BlockEntity frame) {
		return frame != null && frame.getAttachedOrElse(PLACED, false);
	}
}
