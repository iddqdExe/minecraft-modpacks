package mekanism.port.mixin;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import mekanism.api.recipes.vanilla_input.SingleChemicalRecipeInput;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.machine.TileEntityChemicalCrystallizer;
import mekanism.common.tile.machine.TileEntityPigmentMixer;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// У клиента свои holder химикатов. Для предпросмотра в GUI берём рецепты его мира,
// не обращаясь к индексу входов, который в одной JVM мог заполнить сервер.
@Mixin({TileEntityChemicalCrystallizer.class, TileEntityPigmentMixer.class})
abstract class ScreenRecipeMixin {
    @Inject(method = "getRecipe", at = @At("HEAD"), cancellable = true)
    private void mekanism$preview(int index, CallbackInfoReturnable<RecipeHolder<?>> result) {
        var tile = (TileEntityMekanism) (Object) this;
        var level = tile.getLevel();
        if (level == null || !level.isClientSide()) return;
        if (tile instanceof TileEntityChemicalCrystallizer crystallizer) {
            var input = new SingleChemicalRecipeInput(mekanism$contents(crystallizer.inputTank));
            result.setReturnValue(MekanismRecipeType.getRecipeFor(MekanismRecipeType.CRYSTALLIZING.get(), input, level).orElse(null));
        } else if (tile instanceof TileEntityPigmentMixer mixer) {
            var input = new BiChemicalRecipeInput(mekanism$contents(mixer.leftInputTank), mekanism$contents(mixer.rightInputTank));
            result.setReturnValue(MekanismRecipeType.getRecipeFor(MekanismRecipeType.PIGMENT_MIXING.get(), input, level).orElse(null));
        }
    }

    private static ChemicalStack mekanism$contents(IChemicalTank tank) {
        return tank.resource().toStack(tank.amountAsInt());
    }
}
