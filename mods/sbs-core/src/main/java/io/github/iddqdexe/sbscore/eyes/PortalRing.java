package io.github.iddqdexe.sbscore.eyes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;

import java.util.HashSet;

public final class PortalRing {
	private PortalRing() {}

	// BlockPattern.find ищет во всём кубе, включая соседние этажи. Для нажатой
	// рамки подходят лишь три центра в её плоскости. Форму проверяет сам EndRem.
	public static BlockPattern.BlockPatternMatch match(BlockPattern pattern, LevelReader level, BlockPos clicked) {
		Direction inward = level.getBlockState(clicked).getValue(EndPortalFrameBlock.FACING);
		for (int offset = -1; offset <= 1; offset++) {
			var center = clicked.relative(inward, 2).relative(inward.getClockWise(), offset);
			var match = pattern.matches(level, center.offset(2, 0, 2), Direction.DOWN, Direction.SOUTH);
			if (match != null) return match;
		}
		return null;
	}

	public static boolean isSlot(BlockPos corner, BlockPos pos) {
		int x = Math.abs(corner.getX() - 2 - pos.getX());
		int z = Math.abs(corner.getZ() - 2 - pos.getZ());
		return corner.getY() == pos.getY() && ((x == 2 && z < 2) || (z == 2 && x < 2));
	}

	public static boolean required(UseOnContext context) {
		return EyeRule.REQUIRED.equals(BuiltInRegistries.ITEM.getKey(context.getItemInHand().getItem()));
	}

	public static boolean allowed(ServerLevel level, UseOnContext context, BlockPattern.BlockPatternMatch match) {
		if (match == null) return false;
		boolean reward = required(context);
		if (reward && !SliderReward.valid(level, context.getItemInHand())) return reject(context);

		var corner = match.getFrontTopLeft();
		var names = new HashSet<String>();
		boolean complete = true;
		boolean unique = true;
		for (var pos : BlockPos.betweenClosed(corner.offset(-4, 0, -4), corner)) {
			if (!isSlot(corner, pos) || pos.equals(context.getClickedPos())) continue;
			if (!level.getBlockState(pos).getValue(EndPortalFrameBlock.HAS_EYE)) {
				complete = false;
				continue;
			}
			var frame = level.getBlockEntity(pos);
			String name = frame == null ? "" : frame.saveCustomOnly(level.registryAccess()).getStringOr("eye_inside", "");
			if (name.isEmpty() || name.equals("empty") || !names.add(name)) unique = false;
			if (name.equals(EyeRule.REQUIRED.getPath()) && SliderReward.placed(frame)) reward = true;
		}
		return !complete || (reward && unique) || reject(context);
	}

	public static boolean reject(UseOnContext context) {
		if (context.getPlayer() != null) {
			var item = BuiltInRegistries.ITEM.get(EyeRule.REQUIRED).orElseThrow().value();
			context.getPlayer().sendOverlayMessage(Component.translatable("hint.sbs_core.slider_eye", item.getDefaultInstance().getHoverName()));
		}
		return false;
	}
}
