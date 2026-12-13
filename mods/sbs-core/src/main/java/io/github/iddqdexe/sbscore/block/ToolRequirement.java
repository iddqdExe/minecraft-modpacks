package io.github.iddqdexe.sbscore.block;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class ToolRequirement {
	// Только серверный поток. После выхода игрока таймер больше не нужен.
	private static final Map<ServerPlayer, Long> NEXT_HINT = new WeakHashMap<>();

	private ToolRequirement() {}

	public static boolean matches(BlockState state, ItemStack stack) {
		var tool = stack.get(DataComponents.TOOL);
		if (tool == null) return false;
		if (tool.getMiningSpeed(state) > 1) return true;
		// После ослабления кремня скорость равна 1. Запрет дропа из-за ступени может
		// стоять перед правилом типа, поэтому просматриваем все положительные правила.
		return tool.rules().stream().anyMatch(rule -> rule.correctForDrops().orElse(false) && state.is(rule.blocks()));
	}

	public static void hint(ServerPlayer player, BlockState state) {
		long now = Util.getMillis();
		if (now < NEXT_HINT.getOrDefault(player, Long.MIN_VALUE)) return;
		NEXT_HINT.put(player, now + 2000);
		String type = state.is(BlockTags.LOGS) || state.is(BlockTags.MINEABLE_WITH_AXE) ? "axe"
				: state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? "shovel" : "pickaxe";
		player.sendOverlayMessage(Component.translatable("hint.sbs_core.requires_" + type));
	}
}
