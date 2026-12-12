package mekanism.port.mixin;

import mekanism.client.gui.GuiMekanism;
import mekanism.port.core.client.RecipeViewerScreens;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class RecipeViewerScreenMixin {
    @Shadow public abstract @Nullable Screen screen();

    // До removed() старого экрана, как в MekanismJeiScreenHooks.
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void mekanism$openingRecipes(@Nullable Screen next, CallbackInfo ci) {
        if (screen() instanceof GuiMekanism<?> current && RecipeViewerScreens.matches(next)) {
            current.switchingToRecipeViewer = true;
        }
    }
}
