package mekanism.port.mixin;

import mekanism.api.recipes.vanilla_input.SingleChemicalRecipeInput;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.tile.machine.TileEntityChemicalCrystallizer;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// У клиента свои holder химикатов. Для предпросмотра в GUI берём рецепты его мира,
// не обращаясь к индексу входов, который в одной JVM мог заполнить сервер.
@Mixin(TileEntityChemicalCrystallizer.class)
abstract class ScreenRecipeMixin {
    @Inject(method = "getRecipe", at = @At("HEAD"), cancellable = true)
    private void mekanism$preview(int index, CallbackInfoReturnable<RecipeHolder<?>> result) {
        var tile = (TileEntityChemicalCrystallizer) (Object) this;
        var level = tile.getLevel();
        if (level != null && level.isClientSide()) {
            var tank = tile.inputTank;
            var input = new SingleChemicalRecipeInput(tank.resource().toStack(tank.amountAsInt()));
            result.setReturnValue(MekanismRecipeType.getRecipeFor(MekanismRecipeType.CRYSTALLIZING.get(), input, level).orElse(null));
        }
    }
}
