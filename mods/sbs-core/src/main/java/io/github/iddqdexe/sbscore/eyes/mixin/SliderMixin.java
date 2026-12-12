package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.IslandBalance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.entity.monster.dungeon.boss.Slider", remap = false)
abstract class SliderMixin {
	@Inject(method = "start", at = @At("HEAD"))
	private void sbs$fightSize(CallbackInfo ci) {
		IslandBalance.start((LivingEntity) (Object) this);
	}

	@ModifyExpressionValue(method = "getVelocityIncrease", at = @At(value = "INVOKE", target =
			"Lcom/aetherteam/aetherii/entity/monster/dungeon/boss/Slider;getHealth()F"), require = 2)
	private float sbs$keepPace(float health) {
		return IslandBalance.scaledHealth((LivingEntity) (Object) this, health);
	}

	// Проверка до первого урона сохраняет спящего босса и оставляет дверь комнаты открытой.
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void sbs$checkAltar(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> result) {
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !EyeRule.canWake(level, source.getEntity())) {
			result.setReturnValue(false);
		}
	}
}
