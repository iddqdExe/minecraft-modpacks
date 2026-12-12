package mekanism.port.mixin;

import mekanism.client.ClientTickHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void mekanism$scroll(long window, double x, double y, CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() == null && ClientTickHandler.onMouseEvent(y)) ci.cancel();
    }
}
