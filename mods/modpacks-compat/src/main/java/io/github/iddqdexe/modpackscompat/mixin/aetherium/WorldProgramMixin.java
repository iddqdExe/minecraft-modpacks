package io.github.iddqdexe.modpackscompat.mixin.aetherium;

import io.github.iddqdexe.modpackscompat.compat.EtherealCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.spacebod.aetherium.shaders.engine.WorldProgram", remap = false)
public abstract class WorldProgramMixin {
	// isLines принудительно выбирает VanillaCoreTransformer даже для GLSL compatibility.
	// У Ethereal нет собственного расширения линий. В обычной ветке VanillaTransformer
	// распознаёт LineWidth по формату вершин и сам строит полоску из пар вершин.
	@ModifyArg(method = "compile", index = 8, at = @At(value = "INVOKE",
			target = "Ldev/spacebod/aetherium/shaders/engine/WorldInterface;prepare("
					+ "Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;"
					+ "Ldev/spacebod/aetherium/shaders/pipeline/transform/transformer/VanillaInterface$TransformSource;"
					+ "Ldev/spacebod/aetherium/shaders/gl/blending/AlphaTest;ZZZZZ[I[IZ"
					+ "Ldev/spacebod/aetherium/shaders/pipeline/transform/lowering/LoweringParameters$Glint;Z)"
					+ "Ldev/spacebod/aetherium/shaders/engine/WorldInterface$Prepared;"))
	private static boolean modpacksCompat$useCoreLines(boolean isLines) {
		return isLines && !EtherealCompat.active();
	}
}
