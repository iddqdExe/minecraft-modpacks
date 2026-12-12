package io.github.iddqdexe.sbscore.eyes.mixin;

import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.PortalRing;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
abstract class PortalEntryMixin {
	@Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
	private void sbs$entry(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<TeleportTransition> cir) {
		if (level.dimension() == Level.END || !EyeRule.enabled(level)
				|| PortalRing.canEnter(level, pos, PortalShape.sbs$pattern(true))) return;
		if (entity instanceof ServerPlayer player) {
			player.sendOverlayMessage(Component.translatable("hint.sbs_core.invalid"));
		}
		cir.setReturnValue(null);
	}
}
