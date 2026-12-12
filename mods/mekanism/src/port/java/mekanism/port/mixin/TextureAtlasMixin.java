package mekanism.port.mixin;

import mekanism.client.render.MekanismRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {
    @Inject(method = "upload", at = @At("TAIL"))
    private void mekanism$onAtlasUpload(CallbackInfo ci) {
        MekanismRenderer.onStitch((TextureAtlas) (Object) this);
    }
}
