package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.PortalRing;
import io.github.iddqdexe.sbscore.eyes.SliderReward;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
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
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void sbs$protect(Level world, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (!EyeRule.enabled(world) || !EyeRule.isEye(BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()))) return;
		player.sendOverlayMessage(Component.translatable("hint.sbs_core.no_throw"));
		cir.setReturnValue(InteractionResult.FAIL);
	}

	// После выбора пустого гнезда, до чтения EndRem старых блоков и расхода.
	@Inject(method = "useOn", cancellable = true, at = @At(value = "INVOKE",
			target = "Lcom/teamremastered/endrem/block/AncientPortalFrame;isFrameAbsent(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/context/UseOnContext;Lnet/minecraft/core/BlockPos;)Z"))
	private void sbs$check(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (!(context.getLevel() instanceof ServerLevel level) || !EyeRule.enabled(level)) return;
		var ring = PortalRing.match(PortalShape.sbs$pattern(false), level, context.getClickedPos());
		if (!PortalRing.allowed(level, context, ring)) cir.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "useOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
	private void sbs$place(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (context.getLevel() instanceof ServerLevel level && EyeRule.enabled(level) && PortalRing.required(context)) {
			SliderReward.place(level, context.getItemInHand(), level.getBlockEntity(context.getClickedPos()));
		}
	}

	@WrapOperation(method = "useOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/pattern/BlockPattern;find(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
	private BlockPattern.BlockPatternMatch sbs$find(BlockPattern pattern, LevelReader level, BlockPos pos,
			Operation<BlockPattern.BlockPatternMatch> original) {
		return EyeRule.enabled(level) ? PortalRing.match(pattern, level, pos) : original.call(pattern, level, pos);
	}
}
