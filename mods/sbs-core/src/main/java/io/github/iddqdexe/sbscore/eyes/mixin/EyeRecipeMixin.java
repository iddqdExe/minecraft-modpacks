package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// При загрузке ресурсов нет scoreboard мира. Проверяем точный рецепт при крафте,
// чтобы выключение правил сразу возвращало исходное поведение EndRem.
@Mixin(ShapedRecipe.class)
abstract class EyeRecipeMixin {
	@ModifyReturnValue(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
			at = @At("RETURN"))
	private boolean sbs$craft(boolean matches, CraftingInput input, Level world) {
		if (!matches || !(world instanceof ServerLevel level) || !EyeRule.enabled(level)) return matches;
		var key = ResourceKey.create(Registries.RECIPE, EyeRule.REQUIRED);
		var recipe = level.getServer().getRecipeManager().byKey(key).orElse(null);
		return recipe == null || recipe.value() != (Object) this;
	}
}
