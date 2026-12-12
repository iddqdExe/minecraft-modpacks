package io.github.iddqdexe.sbscore.eyes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;

import java.util.HashSet;
import java.util.Set;

public final class PortalRing {
	private static final Identifier FRAME = Identifier.parse("endrem:ancient_portal_frame");
	private static final int OPTIONAL_LIMIT = 12 - EyeRule.MANDATORY.size();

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
		var present = inspect(level, context, match);
		if (present == null) return false;
		var id = BuiltInRegistries.ITEM.getKey(context.getItemInHand().getItem());
		if (present.contains(id)) return hint(context, "duplicate", EyeRule.name(id));
		if (!EyeRule.unlocked(level, id)) return hint(context, "locked", context.getItemInHand().getHoverName());
		if (required(context) && !SliderReward.valid(level, context.getItemInHand())) {
			return hint(context, "slider_eye", EyeRule.name(id));
		}
		if (EyeRule.OPTIONAL.contains(id) && !roomForOptional(present)) {
			var missing = EyeRule.MANDATORY.stream().filter(eye -> !present.contains(eye)).findFirst().orElseThrow();
			return hint(context, missing.equals(EyeRule.REQUIRED) ? "slider_eye" : "reserved", EyeRule.name(missing));
		}
		return true;
	}

	// Не более восьми необязательных, даже если свободных гнёзд ещё несколько.
	static boolean roomForOptional(Set<Identifier> present) {
		return optionalCount(present) < OPTIONAL_LIMIT;
	}

	private static long optionalCount(Set<Identifier> present) {
		return present.stream().filter(EyeRule.OPTIONAL::contains).count();
	}

	// Старое поле портала могло сохраниться в мире ещё до включения правил.
	// Проверяем только кольцо, внутри которого находится блок входа.
	public static boolean canEnter(ServerLevel level, BlockPos entrance, BlockPattern filled) {
		for (var center : BlockPos.betweenClosed(entrance.offset(-1, 0, -1), entrance.offset(1, 0, 1))) {
			var match = filled.matches(level, center.offset(2, 0, 2), Direction.DOWN, Direction.SOUTH);
			if (match == null) continue;
			var eyes = read(level, match);
			if (eyes != null && eyes.size() == 12 && eyes.containsAll(EyeRule.MANDATORY)) return true;
		}
		return false;
	}

	// Сверяем и уже установленные глаза: мир мог быть сохранён до включения правил.
	static Set<Identifier> inspect(ServerLevel level, UseOnContext context, BlockPattern.BlockPatternMatch match) {
		if (match == null) {
			hint(context, "shape");
			return null;
		}
		var present = read(level, match);
		if (present == null) hint(context, "invalid");
		return present;
	}

	private static Set<Identifier> read(ServerLevel level, BlockPattern.BlockPatternMatch match) {
		var corner = match.getFrontTopLeft();
		var present = new HashSet<Identifier>();
		for (var pos : BlockPos.betweenClosed(corner.offset(-4, 0, -4), corner)) {
			if (!isSlot(corner, pos) || !level.getBlockState(pos).getValue(EndPortalFrameBlock.HAS_EYE)) continue;
			var frame = level.getBlockEntity(pos);
			String name = frame == null ? "" : frame.saveCustomOnly(level.registryAccess()).getStringOr("eye_inside", "");
			var eye = Identifier.tryBuild("endrem", name);
			if (frame == null || !FRAME.equals(BuiltInRegistries.BLOCK.getKey(frame.getBlockState().getBlock()))
					|| eye == null || !EyeRule.unlocked(level, eye) || !present.add(eye)
					|| (EyeRule.REQUIRED.equals(eye) && !SliderReward.placed(frame))) {
				return null;
			}
		}
		return optionalCount(present) <= OPTIONAL_LIMIT ? present : null;
	}

	static boolean hint(UseOnContext context, String key, Object... args) {
		if (context.getPlayer() != null) {
			context.getPlayer().sendOverlayMessage(Component.translatable("hint.sbs_core." + key, args));
		}
		return false;
	}
}
