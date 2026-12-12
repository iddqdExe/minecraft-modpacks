package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.port.data.ServerDataConverter;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Comparator;
import java.util.stream.Stream;

@Mixin(RecipeMap.class)
public abstract class RecipeMapMixin {
    // NeoForge разрешал пересечения рецептов явным приоритетом. При равном приоритете порядок сохраняется.
    @ModifyExpressionValue(method = "create", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Recipe<?>>> aether_ii$priorities(Stream<Holder.Reference<Recipe<?>>> recipes) {
        var priorities = ServerDataConverter.recipePriorities();
        if (priorities.isEmpty()) return recipes;
        return recipes.sorted(Comparator.<Holder.Reference<Recipe<?>>>comparingInt(
                recipe -> priorities.getOrDefault(recipe.key().identifier().toString(), 0)).reversed());
    }
}
