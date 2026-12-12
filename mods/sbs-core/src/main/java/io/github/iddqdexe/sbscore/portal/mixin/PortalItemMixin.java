package io.github.iddqdexe.sbscore.portal.mixin;

import io.github.iddqdexe.sbscore.portal.AetherGate;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.item.miscellaneous.AetherPortalItem", remap = false)
abstract class PortalItemMixin {
	// Стартовый предмет ставит сразу активный портал, минуя проверку рамки.
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void sbs$skipReadyFrame(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (AetherGate.restricts(context.getLevel())) cir.setReturnValue(InteractionResult.FAIL);
	}
}
