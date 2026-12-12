package io.github.iddqdexe.sbscore.five.mixin;

import io.github.iddqdexe.sbscore.five.FiveProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor", remap = false)
public abstract class RecipeMonitorMixin {
	@Unique
	private BlockEntity sbsFive$machine;

	// У машины и каждой дорожки фабрики есть свой монитор. Уровень появится позже.
	@Inject(method = "<init>(Lmekanism/common/recipe/lookup/IRecipeLookupHandler;ZI)V", at = @At("RETURN"))
	private void sbsFive$rememberMachine(@Coerce Object handler, boolean itemOutput, int index, CallbackInfo ci) {
		if (handler instanceof BlockEntity machine) sbsFive$machine = machine;
	}

	// CachedRecipe.process вызывает onFinish только после успешных finishProcessing и commit.
	@Inject(method = "setRecipeUsed(Lnet/minecraft/world/item/crafting/RecipeHolder;I)V", at = @At("TAIL"))
	private void sbsFive$completed(RecipeHolder<?> recipe, int operations, CallbackInfo ci) {
		if (recipe != null && sbsFive$machine != null && sbsFive$machine.getLevel() instanceof ServerLevel level) {
			FiveProgress.completed(level.getServer(), recipe.id().identifier(), operations);
		}
	}
}
