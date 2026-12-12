package mekanism.port.mixin;

import mekanism.client.ClientTickHandler;
import mekanism.port.core.client.ViewportEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class MekanismFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void mekanism$vision(Camera camera, int distance, DeltaTracker time, float darken, ClientLevel level,
          CallbackInfoReturnable<FogData> info) {
        var fog = new ViewportEvent(camera, camera.getFluidInCamera(), info.getReturnValue());
        ClientTickHandler.onFogLighting(fog);
        ClientTickHandler.onFog(fog);
    }
}
