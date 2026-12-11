package io.github.iddqdexe.modpackscompat.mixin.create;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.iddqdexe.modpackscompat.compat.CreateAetheriumPipelines;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create × Aetherium: таблица Aetherium знает, какой программой шейдерпака рисовать каждый пайплайн, но в ней только
 * пайплайны игры. Пайплайны Create рисуются без шейдерпака и выпадают из его G-буфера: подвижные части чёрные на фоне
 * неба и просвечивают на фоне блоков. Дописываем в таблицу пайплайны Create — так же, как Create сам делает для Iris
 * ({@code IrisPipelinesMixin}).
 *
 * <p>Типы значений в таблицах Aetherium закрытые ({@code PipelinePrograms$Choice}, {@code ShaderKey}), поэтому значения
 * берём у пайплайнов игры и переносим как есть.
 */
@Pseudo
@Mixin(targets = "dev.spacebod.aetherium.shaders.pipeline.PipelinePrograms", remap = false)
public abstract class AetheriumPipelineProgramsMixin {
	@Shadow(remap = false)
	@Final
	private static Map<RenderPipeline, Object> MAIN;
	@Shadow(remap = false)
	@Final
	private static Map<RenderPipeline, Object> SHADOW;
	@Shadow(remap = false)
	@Final
	private static Set<RenderPipeline> MAIN_REGISTERED;
	@Shadow(remap = false)
	@Final
	private static Set<RenderPipeline> SHADOW_REGISTERED;
	@Shadow(remap = false)
	@Final
	private static Set<RenderPipeline> MAIN_MISSES;
	@Shadow(remap = false)
	@Final
	private static Set<RenderPipeline> SHADOW_MISSES;
	@Shadow(remap = false)
	@Final
	private static List<RenderPipeline> MAIN_ORDER;
	@Shadow(remap = false)
	@Final
	private static List<RenderPipeline> SHADOW_ORDER;

	@Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
	private static void modpacksCompat$addCreatePipelines(CallbackInfo ci) {
		CreateAetheriumPipelines.register(
				new CreateAetheriumPipelines.Table(MAIN, MAIN_REGISTERED, MAIN_MISSES, MAIN_ORDER),
				new CreateAetheriumPipelines.Table(SHADOW, SHADOW_REGISTERED, SHADOW_MISSES, SHADOW_ORDER));
	}
}
