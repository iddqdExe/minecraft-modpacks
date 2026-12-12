package mekanism.port.mixin;

import java.util.Collection;
import java.util.List;
import mekanism.common.recipe.MekanismRecipeType;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MekanismRecipeType.class)
abstract class RecipeViewerRecipesMixin {
    @Shadow protected abstract Collection<RecipeHolder<?>> getRecipesUncached(SynchronizedRecipes recipes);

    // У RecipeViewerUtils и ChemicalConversionSlotDisplay нет Level. При просмотре на клиенте
    // читаем его собственный индекс, не заполняя общий кэш машин объектами другого мира.
    @Inject(method = "getRecipes(Lnet/minecraft/world/level/Level;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void mekanism$viewerRecipes(@Nullable Level level, CallbackInfoReturnable<List<RecipeHolder<?>>> cir) {
        if (level != null) return;
        var client = Minecraft.getInstance();
        if (client != null && client.isSameThread() && client.level != null) {
            var recipes = client.level.recipeAccess().getSynchronizedRecipes();
            cir.setReturnValue(getRecipesUncached(recipes).stream()
                    .filter(holder -> !holder.value().placementInfo().isImpossibleToPlace()).toList());
        }
    }
}
