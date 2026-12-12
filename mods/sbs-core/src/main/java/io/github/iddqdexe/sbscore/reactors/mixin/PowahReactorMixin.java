package io.github.iddqdexe.sbscore.reactors.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.iddqdexe.sbscore.reactors.ReactorProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "owmii.powah.block.reactor.ReactorBlockEntity", remap = false)
public abstract class PowahReactorMixin {
	// produce возвращает фактическую прибавку до отдачи энергии соседям в этом же тике.
	@ModifyExpressionValue(method = "postTick", at = @At(value = "INVOKE",
			target = "Lowmii/powah/lib/logistics/energy/Energy;produce(J)J"))
	private long sbsCore$generated(long produced, Level level) {
		if (produced > 0 && level instanceof ServerLevel serverLevel) ReactorProgress.mark(serverLevel);
		return produced;
	}
}
