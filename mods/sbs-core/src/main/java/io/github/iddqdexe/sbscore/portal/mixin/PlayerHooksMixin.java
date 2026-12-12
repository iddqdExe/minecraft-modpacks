package io.github.iddqdexe.sbscore.portal.mixin;

import io.github.iddqdexe.sbscore.portal.AetherGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.event.hooks.PlayerHooks", remap = false)
abstract class PlayerHooksMixin {
	// Тег активаторов может пополняться датапаками. Пропускаем только этот шаг обработки клика.
	@Inject(method = "playerActivatePortal", at = @At("HEAD"), cancellable = true)
	private static void sbs$skipTaggedItem(Player player, Level level, BlockPos pos, Direction face, ItemStack stack,
			InteractionHand hand, boolean cancelled, CallbackInfoReturnable<Boolean> cir) {
		if (AetherGate.restricts(level)) cir.setReturnValue(cancelled);
	}
}
