package io.github.iddqdexe.sbscore.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "baunilla.primity.platform.events.OnUseItemOnBlock", remap = false)
abstract class PrimityUseMixin {
	// Обе руки на обеих сторонах должны пропустить клик до обработчика Smithing.
	@Inject(method = "init", at = @At("HEAD"), cancellable = true)
	private void sbsCore$knapping(UseOnContext context, CallbackInfoReturnable<InteractionResult> result) {
		var player = context.getPlayer();
		if (player == null || !player.isShiftKeyDown() || !player.getMainHandItem().is(Items.FLINT)
				|| !player.getOffhandItem().is(Items.FLINT)
				|| !FabricLoader.getInstance().isModLoaded("smithing_progression")) return;
		result.setReturnValue(InteractionResult.PASS);
		if (context.getHand() == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
			var state = context.getLevel().getBlockState(context.getClickedPos());
			if (!state.is(Blocks.STONE) && !state.is(Blocks.COBBLESTONE)) {
				serverPlayer.sendOverlayMessage(Component.translatable("hint.sbs_core.knapping"));
			}
		}
	}
}
