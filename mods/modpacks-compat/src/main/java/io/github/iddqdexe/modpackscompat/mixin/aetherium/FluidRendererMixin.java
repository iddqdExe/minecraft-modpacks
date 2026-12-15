package io.github.iddqdexe.modpackscompat.mixin.aetherium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.iddqdexe.modpackscompat.compat.EtherealCompat;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.fabric.render.FluidRendererImpl", remap = false)
public abstract class FluidRendererMixin {
	// Sodium выбирает буфер по слою модели до вызова DefaultFluidRenderer.
	// Внутри этого вызова Aetherium уже не может перенести вершины в другой буфер.
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/block/FluidModel;layer()Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;"))
	private ChunkSectionLayer modpacksCompat$oilLayer(ChunkSectionLayer layer, @Local(argsOnly = true) BlockState state) {
		return EtherealCompat.isOpaqueOil(state.getBlock()) ? ChunkSectionLayer.SOLID : layer;
	}
}
