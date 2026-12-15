package io.github.iddqdexe.modpackscompat.mixin.aetherium;

import io.github.iddqdexe.modpackscompat.compat.EtherealCompat;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.spacebod.aetherium.shaders.shaderpack.materialmap.WorldRenderingSettings", remap = false)
public abstract class WorldRenderingSettingsMixin {
	@Inject(method = "setBlockTypeIds", at = @At("RETURN"))
	private void modpacksCompat$oilLayer(Map<?, ?> layers, CallbackInfo ci) {
		EtherealCompat.updateOil(layers != null);
	}
}
