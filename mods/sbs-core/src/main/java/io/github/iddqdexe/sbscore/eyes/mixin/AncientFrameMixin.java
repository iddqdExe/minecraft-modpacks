package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import io.github.iddqdexe.sbscore.eyes.PortalRing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Оставляем проверку повторов самому EndRem, ограничивая её 12 гнёздами.
@Pseudo
@Mixin(targets = "com.teamremastered.endrem.block.AncientPortalFrame", remap = false)
abstract class AncientFrameMixin {
	@WrapOperation(method = "isFrameAbsent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/pattern/BlockPattern;find(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
	private static BlockPattern.BlockPatternMatch sbs$find(BlockPattern pattern, LevelReader level, BlockPos pos,
			Operation<BlockPattern.BlockPatternMatch> original) {
		return EyeRule.enabled(level) ? PortalRing.match(pattern, level, pos) : original.call(pattern, level, pos);
	}

	@WrapOperation(method = "isFrameAbsent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private static BlockEntity sbs$slot(Level level, BlockPos pos, Operation<BlockEntity> original,
			@Local BlockPattern.BlockPatternMatch match) {
		if (EyeRule.enabled(level) && !PortalRing.isSlot(match.getFrontTopLeft(), pos)) return null;
		return original.call(level, pos);
	}
}
