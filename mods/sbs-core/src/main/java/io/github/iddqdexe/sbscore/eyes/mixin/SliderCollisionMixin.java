package io.github.iddqdexe.sbscore.eyes.mixin;

import io.github.iddqdexe.sbscore.eyes.IslandBalance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.entity.ai.goal.boss.CollideGoal", remap = false)
abstract class SliderCollisionMixin {
	@ModifyArgs(method = "tick", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private void sbs$impact(Args args) {
		if (IslandBalance.isles(args.get(0))) args.set(2, 7.5F);
	}
}
