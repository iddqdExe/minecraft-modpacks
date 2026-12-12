package io.github.iddqdexe.sbscore.eyes.mixin;

import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.aetherteam.aetherii.blockentity.AltarBlockEntity", remap = false)
abstract class AltarMixin {
	// Только успешное завершение обработки. Учитываются и воронки, и оба варианта руды.
	@Inject(method = "process", at = @At("RETURN"))
	private void sbs$completed(RegistryAccess registries, RecipeHolder<?> recipe, NonNullList<ItemStack> slots,
			int limit, CallbackInfoReturnable<Boolean> result) {
		if (result.getReturnValueZ() && ((BlockEntity) (Object) this).getLevel() instanceof ServerLevel level) {
			EyeRule.altarResult(level, slots.get(9));
		}
	}
}
