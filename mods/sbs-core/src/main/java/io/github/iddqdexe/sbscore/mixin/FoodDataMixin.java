package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Предел шкалы голода по уровню вместо зашитых 20. Каждая заменённая константа встречается в своём методе один раз.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin implements LevelHunger.Holder {
	@Shadow
	private int foodLevel;
	@Shadow
	private float saturationLevel;

	@Unique
	private int sbsCore$maxFood = LevelHunger.VANILLA_MAX;

	@Override
	public int sbsCore$getMaxFood() {
		return this.sbsCore$maxFood;
	}

	@Override
	public void sbsCore$setMaxFood(int maxFood) {
		this.sbsCore$maxFood = maxFood;
	}

	/** Сколько еды влезает: Mth.clamp(foodLevel + n, 0, 20). */
	@ModifyConstant(method = "add", constant = @Constant(intValue = 20))
	private int sbsCore$addLimit(int original) {
		return this.sbsCore$maxFood;
	}

	/** Можно ли есть: foodLevel < 20. */
	@ModifyConstant(method = "needsFood", constant = @Constant(intValue = 20))
	private int sbsCore$needsFoodLimit(int original) {
		return this.sbsCore$maxFood;
	}

	/** Бег: еды больше 6 из 20 — то есть больше 30% шкалы. */
	@ModifyConstant(method = "hasEnoughFood", constant = @Constant(floatValue = 6.0F))
	private float sbsCore$sprintThreshold(float original) {
		return this.sbsCore$maxFood * 0.3F;
	}

	/** Сервер: предел по текущему уровню; лишнее после траты уровней срезаем. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void sbsCore$updateMax(ServerPlayer player, CallbackInfo ci) {
		this.sbsCore$maxFood = LevelHunger.maxFood(player);
		if (this.foodLevel > this.sbsCore$maxFood) {
			this.foodLevel = this.sbsCore$maxFood;
		}
		if (this.saturationLevel > this.foodLevel) {
			this.saturationLevel = this.foodLevel;
		}
	}

	/** Быстрая регенерация за счёт насыщения — при полной шкале (в ванили 20). */
	@ModifyConstant(method = "tick", constant = @Constant(intValue = 20))
	private int sbsCore$fastRegenThreshold(int original) {
		return this.sbsCore$maxFood;
	}

	/** Медленная регенерация — от «полная минус одно деление» (в ванили 18 из 20). */
	@ModifyConstant(method = "tick", constant = @Constant(intValue = 18))
	private int sbsCore$slowRegenThreshold(int original) {
		return this.sbsCore$maxFood - 2;
	}
}
