package io.github.iddqdexe.sbscore.enderite.mixin;

import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import io.github.iddqdexe.sbscore.enderite.FurnaceHint;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlastFurnaceBlockEntity.class)
abstract class BlastFurnaceMenuMixin {
	@Inject(method = "createMenu", at = @At("RETURN"))
	private void sbs$hint(int id, Inventory inventory, CallbackInfoReturnable<AbstractContainerMenu> cir) {
		if (inventory.player instanceof ServerPlayer player && EnderiteGate.enabled(player.level())) {
			cir.getReturnValue().addSlotListener(new FurnaceHint(player));
		}
	}
}
