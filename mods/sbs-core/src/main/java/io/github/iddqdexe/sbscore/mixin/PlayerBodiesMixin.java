package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.lives.SharedLives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.adio501.unbreakablesmithing.PlayerBodies", remap = false)
public abstract class PlayerBodiesMixin {
	// В Smithing 1.21.110 этот метод вызывает только Crawling.tick при истечении таймера.
	// Спасение через Crawling.revive сюда не попадает. false означает, что тело не создано.
	@Inject(method = "incapacitate", at = @At("RETURN"))
	private static void sbsCore$timeout(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
		SharedLives.timeout(player, cir.getReturnValueZ());
	}

	// Только при выходе в нокауте Smithing передаёт ожидание телу и обнуляет таймер игрока.
	@Inject(method = "logout", at = @At(value = "INVOKE",
			target = "Lcom/adio501/unbreakablesmithing/CrawlAccess;smithing$crawlTicks(I)V"))
	private static void sbsCore$leftDowned(ServerPlayer player, CallbackInfo ci) {
		SharedLives.leftDowned(player);
	}

	@Inject(method = "restore", at = @At("RETURN"))
	private static void sbsCore$restored(ServerPlayer player, Mannequin body, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) SharedLives.bodyResolved(player, true);
	}
}
