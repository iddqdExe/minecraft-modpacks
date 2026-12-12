package io.github.iddqdexe.sbscore.portal.mixin;

import io.github.iddqdexe.sbscore.portal.AetherGate;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.attachment.player.AetherIIPlayerAttachment", remap = false)
abstract class PlayerAttachmentMixin {
	// Опция spawn_in_aether при первом входе переносит игрока без рамки и меняет точку возрождения.
	@Inject(method = "startInAether", at = @At("HEAD"), cancellable = true)
	private void sbs$skipInitialTeleport(Player player, CallbackInfo ci) {
		if (AetherGate.restricts(player.level())) ci.cancel();
	}
}
