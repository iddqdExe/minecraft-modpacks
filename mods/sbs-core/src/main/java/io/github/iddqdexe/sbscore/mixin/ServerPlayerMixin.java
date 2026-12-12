package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.lives.SharedLives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "die", at = @At("TAIL"))
	private void sbsCore$afterDeath(DamageSource source, CallbackInfo ci) {
		SharedLives.afterDeath((ServerPlayer) (Object) this);
	}
}
