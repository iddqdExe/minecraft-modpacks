package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import io.github.iddqdexe.sbscore.lives.SharedLives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	// Переносим только опыт. Инвентарь, статистику смерти и счёт жизней ведут прежние обработчики.
	@Inject(method = "restoreFrom", at = @At("TAIL"))
	private void sbsCore$keepExperience(ServerPlayer previous, boolean alive, CallbackInfo ci) {
		if (alive) return;
		var player = (ServerPlayer) (Object) this;
		player.experienceLevel = previous.experienceLevel;
		player.totalExperience = previous.totalExperience;
		player.experienceProgress = previous.experienceProgress;
		LevelHunger.respawn(player);
	}

	@Inject(method = "die", at = @At("TAIL"))
	private void sbsCore$afterDeath(DamageSource source, CallbackInfo ci) {
		SharedLives.afterDeath((ServerPlayer) (Object) this);
	}
}
