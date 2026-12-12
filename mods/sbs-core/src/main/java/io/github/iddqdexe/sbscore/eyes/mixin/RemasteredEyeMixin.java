package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.PortalRing;
import io.github.iddqdexe.sbscore.eyes.SliderReward;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.teamremastered.endrem.item.EREnderEye", remap = false)
abstract class RemasteredEyeMixin {
	// После проверки формы и повторов, до первой мутации мира и расхода.
	@Inject(method = "useOn", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/Block;pushEntitiesUp(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private void sbs$check(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (!EyeRule.ACTIVE || !(context.getLevel() instanceof ServerLevel level)) return;
		var ring = PortalRing.match(PortalShape.sbs$pattern(false), level, context.getClickedPos());
		if (!PortalRing.allowed(level, context, ring)) cir.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "useOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
	private void sbs$place(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (EyeRule.ACTIVE && context.getLevel() instanceof ServerLevel level && PortalRing.required(context)) {
			SliderReward.place(level, context.getItemInHand(), level.getBlockEntity(context.getClickedPos()));
		}
	}

	@WrapOperation(method = "useOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/pattern/BlockPattern;find(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
	private BlockPattern.BlockPatternMatch sbs$find(BlockPattern pattern, LevelReader level, BlockPos pos,
			Operation<BlockPattern.BlockPatternMatch> original) {
		return EyeRule.ACTIVE ? PortalRing.match(pattern, level, pos) : original.call(pattern, level, pos);
	}
}
