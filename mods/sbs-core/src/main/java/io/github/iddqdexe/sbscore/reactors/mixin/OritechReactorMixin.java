package io.github.iddqdexe.sbscore.reactors.mixin;

import io.github.iddqdexe.sbscore.reactors.ReactorProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "rearth.oritech.block.entity.reactor.NuclearReactorControllerBlockEntity", remap = false)
public abstract class OritechReactorMixin {
	@Shadow private boolean disabledViaRedstone;

	// serverTick передаёт число стержней, израсходовавших топливо вне аварийной остановки.
	// Остаток в порту тратится даже при запрете редстоуном. Берём флаг до его пересчёта.
	@Inject(method = "updateRedstonePorts", at = @At("HEAD"))
	private void sbsCore$activeRods(int hottestTemp, int activeRods, CallbackInfo ci) {
		if (activeRods > 0 && !disabledViaRedstone && ((BlockEntity) (Object) this).getLevel() instanceof ServerLevel level) {
			ReactorProgress.mark(level);
		}
	}
}
