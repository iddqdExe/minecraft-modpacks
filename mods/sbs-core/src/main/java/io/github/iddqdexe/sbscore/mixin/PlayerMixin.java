package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Предел шкалы голода нужен и клиенту: он сам решает, можно ли начать есть и бежать.
 * Уровень сервер и так присылает клиенту, поэтому предел считаем на обеих сторонах одинаково.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Shadow
	protected FoodData foodData;

	@Inject(method = "getBaseExperienceReward", at = @At("HEAD"), cancellable = true)
	private void sbsCore$noDeathOrbs(CallbackInfoReturnable<Integer> result) {
		result.setReturnValue(0);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void sbsCore$updateMaxFood(CallbackInfo ci) {
		((LevelHunger.Holder) this.foodData).sbsCore$setMaxFood(LevelHunger.maxFood((Player) (Object) this));
	}
}
