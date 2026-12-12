package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.iddqdexe.sbscore.eyes.CombatGear;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "mekanism.common.item.gear.ItemMekaSuitArmor", remap = false)
abstract class MekaShieldMixin {
	// Передаём Mekanism только защищаемую часть удара. Энергия тратится на неё с исходным округлением.
	@ModifyVariable(method = "getDamageAbsorbed", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static float sbs$shieldCost(float damage, LivingEntity wearer, DamageSource source, float amount) {
		return damage * CombatGear.shieldScale(wearer, source);
	}

	@ModifyReturnValue(method = "getDamageAbsorbed", at = @At("RETURN"))
	private static float sbs$shieldShare(float ratio, LivingEntity wearer, DamageSource source, float amount) {
		return ratio * CombatGear.shieldScale(wearer, source);
	}
}
