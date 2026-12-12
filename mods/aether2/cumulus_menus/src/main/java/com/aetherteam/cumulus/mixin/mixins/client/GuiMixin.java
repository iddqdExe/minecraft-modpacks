package com.aetherteam.cumulus.mixin.mixins.client;

import com.aetherteam.cumulus.client.OpeningScreenEvents;
import com.aetherteam.cumulus.client.event.listeners.WorldPreviewListener;
import com.aetherteam.cumulus.events.CancellableCallbackImpl;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = Gui.class, priority = 1100)
public abstract class GuiMixin {

    @Shadow @Nullable private Screen screen;

    /**
     * Fires {@link OpeningScreenEvents#POST} when a screen is being set, allowing
     * listeners to replace the screen being opened.
     */
    @ModifyVariable(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), argsOnly = true)
    private Screen cumulus$replaceOpeningScreen(Screen value) {
        if (value != null) {
            Screen replacement = OpeningScreenEvents.POST.invoker().onOpening(this.screen, value);
            if (replacement != null) return replacement;
        }
        return value;
    }

    /**
     * Wraps the call to {@link Screen#extractRenderStateWithTooltipAndSubtitles} inside
     * {@code Gui.extractRenderState} to allow the world preview system to cancel screen rendering.
     */
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void cumulus$wrapScreenExtract(Screen instance, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
        var callback = new CancellableCallbackImpl();

        WorldPreviewListener.onScreenRender(instance, callback);

        if (!callback.isCanceled()) original.call(instance, guiGraphics, mouseX, mouseY, partialTick);
    }
}
