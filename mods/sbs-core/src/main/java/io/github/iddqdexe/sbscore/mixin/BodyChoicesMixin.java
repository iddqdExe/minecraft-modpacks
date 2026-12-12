package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.lives.SharedLives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.adio501.unbreakablesmithing.BodyChoices", remap = false)
public abstract class BodyChoicesMixin {
	@Inject(method = "respawn", at = @At("RETURN"))
	private static void sbsCore$respawned(ServerPlayer player, Mannequin body, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) SharedLives.bodyResolved(player, false);
	}
}
