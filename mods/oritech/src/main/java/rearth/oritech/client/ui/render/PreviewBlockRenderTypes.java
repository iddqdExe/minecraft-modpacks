package rearth.oritech.client.ui.render;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import rearth.oritech.Oritech;

/** Unlit CTM previews retain depth testing, cutout edges and translucent glass. */
public final class PreviewBlockRenderTypes {

    // Порт: в 26.3 у RenderPipeline нет toBuilder(), поэтому общая часть вынесена в сниппет,
    // а оба пайплайна строятся от него (translucent отличается только смешиванием, как в оригинале).
    private static final RenderPipeline.Snippet PREVIEW_SNIPPET = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("ALPHA_CUTOUT", 0.1f)
            .buildSnippet();
    private static final RenderPipeline CUTOUT_PIPELINE = RenderPipeline.builder(PREVIEW_SNIPPET)
            .withLocation(Oritech.id("pipeline/preview_cutout"))
            .build();
    private static final RenderPipeline TRANSLUCENT_PIPELINE = RenderPipeline.builder(PREVIEW_SNIPPET)
            .withLocation(Oritech.id("pipeline/preview_translucent"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();

    public static final RenderType CUTOUT = RenderType.create("oritech_preview_cutout",
            RenderSetup.builder(CUTOUT_PIPELINE)
                    .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                    .createRenderSetup());
    public static final RenderType TRANSLUCENT = RenderType.create("oritech_preview_translucent",
            RenderSetup.builder(TRANSLUCENT_PIPELINE)
                    .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                    .sortOnUpload()
                    .createRenderSetup());

    private PreviewBlockRenderTypes() {}

    // Порт: события NeoForge RegisterRenderPipelinesEvent в ванили и Fabric нет. Пайплайн и без регистрации
    // скомпилируется при первом использовании (PipelineCache#get). RenderPipelines.registerOptional лишь добавляет его
    // в список предкомпиляции при перезагрузке шейдеров (как делало событие NeoForge); «optional» — чтобы ошибка
    // компиляции не роняла загрузку ресурсов. Вызывать из клиентской инициализации (OritechClient), до загрузки ресурсов.
    public static void register() {
        RenderPipelines.registerOptional(CUTOUT_PIPELINE);
        RenderPipelines.registerOptional(TRANSLUCENT_PIPELINE);
    }
}
