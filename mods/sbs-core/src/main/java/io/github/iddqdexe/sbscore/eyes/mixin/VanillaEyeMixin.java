package io.github.iddqdexe.sbscore.eyes.mixin;

import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Даже если в конфиге EndRem разрешили USE_EYE_OF_ENDER.
@Mixin(value = EnderEyeItem.class, priority = 1100)
abstract class VanillaEyeMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void sbs$vanilla(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (context.getLevel() instanceof ServerLevel level && EyeRule.enabled(level)
				&& level.getBlockState(context.getClickedPos()).is(Blocks.END_PORTAL_FRAME)) {
			if (context.getPlayer() != null) context.getPlayer().sendOverlayMessage(Component.translatable("hint.sbs_core.vanilla"));
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
