package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Учитываем и FRAME_HAS_RANDOM_EYE: при 12 удачных бросках ваниль сразу создаёт портал.
@Mixin(StrongholdPieces.PortalRoom.class)
abstract class StrongholdMixin {
	@ModifyExpressionValue(method = "postProcess", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextFloat()F"))
	private float sbs$emptyFrame(float roll) {
		return EyeRule.ACTIVE ? 0.0F : roll;
	}
}
