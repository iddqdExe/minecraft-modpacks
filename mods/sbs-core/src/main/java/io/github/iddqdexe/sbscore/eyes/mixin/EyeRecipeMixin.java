package io.github.iddqdexe.sbscore.eyes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.iddqdexe.sbscore.eyes.EyeRule;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.LinkedHashMap;
import java.util.Map;

// Исключаем рецепт и его открытие до загрузки реестров, в том числе при /reload.
@Mixin(FileToIdConverter.class)
abstract class EyeRecipeMixin {
	@ModifyReturnValue(method = "listMatchingResources", at = @At("RETURN"))
	private Map<Identifier, Resource> sbs$withoutRecipe(Map<Identifier, Resource> files) {
		if (!EyeRule.ACTIVE) return files;
		String path = EyeRule.REQUIRED.getPath() + ".json";
		var recipe = EyeRule.REQUIRED.withPath("recipe/" + path);
		var unlock = EyeRule.REQUIRED.withPath("advancement/recipes/" + path);
		if (!files.containsKey(recipe) && !files.containsKey(unlock)) return files;
		var filtered = new LinkedHashMap<>(files);
		filtered.remove(recipe);
		filtered.remove(unlock);
		return filtered;
	}
}
