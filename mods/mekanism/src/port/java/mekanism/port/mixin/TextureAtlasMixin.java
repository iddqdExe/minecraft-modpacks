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
        TextureAtlas atlas = (TextureAtlas) (Object) this;
        MekanismRenderer.onStitch(atlas);
        if (atlas.location().equals(TextureAtlas.LOCATION_BLOCKS)) {
            mekanism.client.render.outline.Outlines.reset();
            mekanism.client.render.tileentity.RenderSeismicVibrator.resetCached();
            mekanism.client.render.tileentity.RenderPigmentMixer.resetCached();
        }
    }
}
