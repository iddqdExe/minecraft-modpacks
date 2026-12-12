package io.github.iddqdexe.sbscore.enderite.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.iddqdexe.sbscore.enderite.EnderiteGate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SingleItemRecipe.class)
abstract class BlastingRecipeMixin {
	// matches вызывается и при повторном использовании последнего рецепта домны.
	@ModifyReturnValue(method = "matches(Lnet/minecraft/world/item/crafting/SingleRecipeInput;Lnet/minecraft/world/level/Level;)Z",
			at = @At("RETURN"))
	private boolean sbs$blast(boolean matches, SingleRecipeInput input, Level world) {
		if (!matches || !((Object) this instanceof BlastingRecipe) || !(world instanceof ServerLevel level)
				|| !EnderiteGate.locked(input.item(), level)) return matches;
		var recipe = level.recipeAccess().byKey(EnderiteGate.SCRAP).orElse(null);
		return recipe == null || recipe.value() != (Object) this;
	}
}
