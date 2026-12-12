package io.github.iddqdexe.sbscore.portal.test.mixin;

import io.github.iddqdexe.sbscore.portal.test.PortalFixture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class OverlayMixin {
	@Inject(method = "sendOverlayMessage", at = @At("HEAD"))
	private void sbs$capture(Component message, CallbackInfo ci) {
		PortalFixture.lastOverlay = message;
	}

	@Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"))
	private void sbs$captureHint(Component message, CallbackInfo ci) {
		PortalFixture.lastMessage = message;
	}
}
