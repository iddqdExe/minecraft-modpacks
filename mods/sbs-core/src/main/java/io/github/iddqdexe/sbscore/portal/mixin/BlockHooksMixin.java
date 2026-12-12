package io.github.iddqdexe.sbscore.portal.mixin;

import io.github.iddqdexe.sbscore.portal.AetherGate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.event.hooks.BlockHooks", remap = false)
abstract class BlockHooksMixin {
	// Источник от раздатчика или обновления соседей тоже не должен открывать портал.
	@Inject(method = "activatePortalFromBlockUpdate", at = @At("HEAD"), cancellable = true)
	private static void sbs$skipWater(LevelAccessor world, BlockPos pos, boolean cancelled,
			CallbackInfoReturnable<Boolean> cir) {
		if (world instanceof Level level && AetherGate.restricts(level)) cir.setReturnValue(cancelled);
	}
}
