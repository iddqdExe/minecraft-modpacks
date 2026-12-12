package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.iddqdexe.sbscore.eyes.EyeRecovery;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;

// EndRem может завершить useOn уже в HEAD при USE_EYE_OF_ENDER=false.
// Оборачиваем вызов целиком, не полагаясь на порядок двух отменяемых инъекций.
@Mixin(EnderEyeItem.class)
abstract class VanillaEyeMixin {
	@WrapMethod(method = "useOn")
	private InteractionResult sbs$vanilla(UseOnContext context, Operation<InteractionResult> original) {
		if (context.getLevel() instanceof ServerLevel level && EyeRule.enabled(level)
				&& level.getBlockState(context.getClickedPos()).is(Blocks.END_PORTAL_FRAME)) {
			return EyeRecovery.click(level, context, PortalShape.sbs$pattern(false));
		}
		return original.call(context);
	}

	@WrapMethod(method = "use")
	private InteractionResult sbs$afterFrame(Level world, Player player, InteractionHand hand, Operation<InteractionResult> original) {
		if (player instanceof ServerPlayer server && EyeRule.enabled(world) && EyeRecovery.afterClick(server, hand)) {
			return InteractionResult.FAIL;
		}
		return original.call(world, player, hand);
	}
}
