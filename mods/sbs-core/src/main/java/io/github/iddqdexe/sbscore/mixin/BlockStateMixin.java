package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.block.SbsBlockTags;
import io.github.iddqdexe.sbscore.block.ToolRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateMixin {
	@Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
	private void sbsCore$requireTool(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> result) {
		var state = (BlockState) (Object) this;
		if (!state.is(SbsBlockTags.REQUIRES_TOOL) || player.isCreative()
				|| ToolRequirement.matches(state, player.getMainHandItem())) return;
		result.setReturnValue(0F);
		if (player instanceof ServerPlayer serverPlayer) ToolRequirement.hint(serverPlayer, state);
	}
}
