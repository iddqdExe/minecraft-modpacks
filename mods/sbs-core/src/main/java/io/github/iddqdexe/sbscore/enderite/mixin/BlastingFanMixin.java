package io.github.iddqdexe.sbscore.enderite.mixin;

import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "com.zurrtum.create.content.kinetics.fan.processing.AllFanProcessingTypes$BlastingType", remap = false)
abstract class BlastingFanMixin implements EnderiteGate.Blasting {
	@Inject(method = "canProcess", at = @At("HEAD"), cancellable = true)
	private void sbs$canBlast(ItemStack stack, Level level, CallbackInfoReturnable<Boolean> cir) {
		if (EnderiteGate.locked(stack, level)) cir.setReturnValue(false);
	}

	// Для Create пустой список означает сжечь предмет. Только null оставляет его на месте.
	@Inject(method = "process", at = @At("HEAD"), cancellable = true)
	private void sbs$blast(ItemStack stack, Level level, CallbackInfoReturnable<List<ItemStack>> cir) {
		if (EnderiteGate.locked(stack, level)) cir.setReturnValue(null);
	}
}
