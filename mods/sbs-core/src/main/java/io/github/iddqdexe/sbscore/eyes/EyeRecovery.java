package io.github.iddqdexe.sbscore.eyes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Подтверждение относится к одному гнезду и текущему подключению, прогресс принадлежит миру. */
public final class EyeRecovery {
	private static final int TIMEOUT = 20 * 10;
	private static final Map<ServerPlayer, Preview> PREVIEWS = new WeakHashMap<>();

	private record Preview(ResourceKey<Level> world, BlockPos pos, InteractionHand hand, long tick, Identifier eye) {
		boolean matches(ServerLevel level, UseOnContext context) {
			return level.dimension() == world && pos.equals(context.getClickedPos()) && hand == context.getHand()
					&& level.getGameTime() - tick <= TIMEOUT;
		}
	}

	private EyeRecovery() {}

	// При PASS на клиенте EndRem за кликом по рамке может прийти пакет броска.
	public static boolean afterClick(ServerPlayer player, InteractionHand hand) {
		var last = PREVIEWS.get(player);
		return last != null && last.hand == hand && player.level().dimension() == last.world
				&& player.level().getGameTime() - last.tick <= 1;
	}

	public static InteractionResult click(ServerLevel level, UseOnContext context, BlockPattern shape) {
		if (!(context.getPlayer() instanceof ServerPlayer player) || player.isSpectator()) return InteractionResult.FAIL;
		var pos = context.getClickedPos();
		var previous = PREVIEWS.put(player, new Preview(level.dimension(), pos.immutable(), context.getHand(), level.getGameTime(), null));
		if (level.getBlockState(pos).getValue(EndPortalFrameBlock.HAS_EYE)) return InteractionResult.FAIL;
		boolean sneak = player.isShiftKeyDown();
		boolean pending = previous != null && previous.eye != null && previous.matches(level, context);
		if (!sneak && !pending) {
			PortalRing.hint(context, "vanilla");
			return InteractionResult.FAIL;
		}

		var present = PortalRing.inspect(level, context, PortalRing.match(shape, level, pos));
		if (present == null) return InteractionResult.FAIL;
		var choices = choices(level, present);
		if (choices.isEmpty()) {
			PortalRing.hint(context, "no_recovery");
			return InteractionResult.FAIL;
		}
		int index = pending ? choices.indexOf(previous.eye) : -1;
		if (sneak && index >= 0) return install(level, context, previous.eye);
		var selected = choices.get((index + 1) % choices.size());
		PREVIEWS.put(player, new Preview(level.dimension(), pos.immutable(), context.getHand(), level.getGameTime(), selected));
		PortalRing.hint(context, choices.size() > 1 ? "confirm_choice" : "confirm", EyeRule.name(selected));
		return InteractionResult.CONSUME;
	}

	private static List<Identifier> choices(ServerLevel level, Set<Identifier> present) {
		for (var eye : EyeRule.MANDATORY) {
			if (!present.contains(eye) && EyeRule.unlocked(level, eye)) return List.of(eye);
		}
		if (!PortalRing.roomForOptional(present)) return List.of();
		return EyeRule.OPTIONAL.stream().filter(id -> !present.contains(id) && EyeRule.unlocked(level, id)).toList();
	}

	// Временный стек видит только useOn EndRem. Те же проверки и перевод метки
	// в блок, что при обычной установке. При отказе временное право отзывается.
	private static InteractionResult install(ServerLevel level, UseOnContext context, Identifier eye) {
		String token = eye.equals(EyeRule.REQUIRED) ? UUID.randomUUID().toString() : null;
		var stack = token == null ? new ItemStack(BuiltInRegistries.ITEM.get(eye).orElseThrow().value())
				: SliderReward.issue(level, token);
		try {
			var result = stack.getItem().useOn(new Replacement(context, stack));
			if (!result.consumesAction() || !stack.isEmpty()) return InteractionResult.FAIL;
			context.getItemInHand().consume(1, context.getPlayer());
			return result;
		} finally {
			if (token != null) SliderReward.revoke(level, token);
		}
	}

	private static final class Replacement extends UseOnContext {
		Replacement(UseOnContext original, ItemStack stack) {
			super(original.getLevel(), original.getPlayer(), original.getHand(), stack,
					new BlockHitResult(original.getClickLocation(), original.getClickedFace(),
							original.getClickedPos(), original.isInside()));
		}
	}
}
