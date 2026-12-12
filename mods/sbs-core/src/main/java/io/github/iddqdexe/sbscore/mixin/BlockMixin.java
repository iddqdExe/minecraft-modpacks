package io.github.iddqdexe.sbscore.mixin;

import io.github.iddqdexe.sbscore.block.SbsBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Опыт с блока выпадает отдельно от таблицы добычи: {@code DropExperienceBlock.spawnAfterBreak} зовёт
 * {@code tryDropExperience}, и обнуляет его только шёлковое касание. Блоки из тега
 * {@link SbsBlockTags#NO_BLOCK_EXPERIENCE} опыта не дают ни игроку, ни буру Create, ни {@code setblock … destroy}.
 */
@Mixin(Block.class)
public abstract class BlockMixin {
	@Inject(method = "tryDropExperience", at = @At("HEAD"), cancellable = true)
	private void sbsCore$noBlockExperience(ServerLevel level, BlockPos pos, ItemStack tool, IntProvider xpRange,
			CallbackInfo ci) {
		if (((Block) (Object) this).defaultBlockState().is(SbsBlockTags.NO_BLOCK_EXPERIENCE)) {
			ci.cancel();
		}
	}
}
