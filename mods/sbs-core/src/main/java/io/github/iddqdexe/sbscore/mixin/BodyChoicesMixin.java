package io.github.iddqdexe.sbscore.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.iddqdexe.sbscore.hunger.LevelHunger;
import io.github.iddqdexe.sbscore.lives.SharedLives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.Mannequin;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.adio501.unbreakablesmithing.BodyChoices", remap = false)
public abstract class BodyChoicesMixin {
	// В отличие от ванили, Smithing возрождает того же игрока и обнуляет поля напрямую.
	@WrapWithCondition(method = "respawn", at = {
			@At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = "Lnet/minecraft/server/level/ServerPlayer;experienceLevel:I"),
			@At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = "Lnet/minecraft/server/level/ServerPlayer;totalExperience:I")
	}, require = 2)
	private static boolean sbsCore$keepPoints(ServerPlayer player, int value) {
		return false;
	}

	@WrapWithCondition(method = "respawn", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/server/level/ServerPlayer;experienceProgress:F"))
	private static boolean sbsCore$keepProgress(ServerPlayer player, float value) {
		return false;
	}

	@Inject(method = "respawn", at = @At("RETURN"))
	private static void sbsCore$respawned(ServerPlayer player, Mannequin body, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			LevelHunger.respawn(player);
			SharedLives.bodyResolved(player, false);
		}
	}
}
