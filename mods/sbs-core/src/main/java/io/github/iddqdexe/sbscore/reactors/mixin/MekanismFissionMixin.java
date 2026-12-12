package io.github.iddqdexe.sbscore.reactors.mixin;

import io.github.iddqdexe.sbscore.reactors.ReactorProgress;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "mekanism.generators.common.content.fission.FissionReactorMultiblockData", remap = false)
public abstract class MekanismFissionMixin {
	@Shadow public double lastBurnRate;

	// После фиксации транзакции здесь фактический расход за тик, включая дробный.
	@Inject(method = "tick", at = @At("RETURN"))
	private void sbsCore$fission(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
		if (lastBurnRate > 0) ReactorProgress.mark(level);
	}
}
