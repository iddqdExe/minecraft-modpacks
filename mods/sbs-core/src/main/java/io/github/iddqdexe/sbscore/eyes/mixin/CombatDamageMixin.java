package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.iddqdexe.sbscore.eyes.CombatGear;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class CombatDamageMixin {
	@ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
	private float sbs$combatGear(float remaining, DamageSource source, float amount) {
		return CombatGear.afterProtection(remaining, (LivingEntity) (Object) this, source);
	}
}
