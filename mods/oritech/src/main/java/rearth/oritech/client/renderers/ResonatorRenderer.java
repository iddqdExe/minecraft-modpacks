package rearth.oritech.client.renderers;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import rearth.oritech.Oritech;
import rearth.oritech.client.init.OritechClientConfig;

import java.util.Optional;

/**
 * Projects the scan onto visible world surfaces without sampling or loading blocks.
 */
public final class ResonatorRenderer {
    // Порт: в 26.3 у билдера пайплайна нет withUniform/withSampler — ресурсы описываются BindGroupLayout.
    // Projection берём готовым макетом ванили, ScanData и DepthSampler — своим.
    private static final BindGroupLayout SCAN_LAYOUT = BindGroupLayout.builder()
            .withUniform("ScanData", UniformType.UNIFORM_BUFFER)
            .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
            .build();
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(Oritech.id("pipeline/resonator"))
            .withVertexShader(Oritech.id("core/resonator"))
            .withFragmentShader(Oritech.id("core/resonator"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(SCAN_LAYOUT)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();
    // Immutable extraction snapshot consumed by the post-world pass.
    // Порт: вместо статического поля frameScans снимок лежит в LevelRenderState (RenderStateDataKey Fabric):
    // END_MAIN вызывается внутри LevelRenderer.render, до сброса состояния (сброс — в начале следующего извлечения).
    private static final RenderStateDataKey<FrameScans> FRAME_SCANS = RenderStateDataKey.create(() -> Oritech.id("resonator_scans").toString());
    private static Scan pulse;
    private static Scan guidance;
    private static MappableRingBuffer uniforms;
    // Порт: если шейдер не собрался (например, на Vulkan), эффект выключается до выхода из мира, а не роняет игру.
    private static boolean pipelineFailed;

    private record Scan(ClientLevel level, Vec3 origin, Vec3 direction, int color, float range, float horizontalRange,
                        long startedAt) {
    }

    private record FrameScans(Scan pulse, Scan guidance, long now) {
    }

    public static void start(Vec3 origin, Vec3 direction, int color, float range, float horizontalRange, boolean searching) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var scan = new Scan(level, origin, direction, color, range, horizontalRange, System.nanoTime());
        if (searching) pulse = scan;
        else guidance = scan;
    }

    // Порт: подписки NeoForge (RegisterRenderPipelinesEvent, ExtractLevelRenderStateEvent,
    // RenderLevelStageEvent.AfterLevel, ClientPlayerNetworkEvent.LoggingOut) → регистрация пайплайна
    // + события Fabric END_EXTRACTION, END_MAIN и ClientPlayConnectionEvents.DISCONNECT.
    public static void register() {
        // Порт: аналог RegisterRenderPipelinesEvent — RenderPipelines.registerOptional: предкомпиляция при загрузке
        // шейдеров; ошибка компиляции опционального пайплайна только пишется в лог.
        RenderPipelines.registerOptional(PIPELINE);
        LevelExtractionEvents.END_EXTRACTION.register(ResonatorRenderer::onExtractRenderState);
        // Порт: AfterLevel NeoForge (после всего мира) → END_MAIN: конец главного прохода графа кадра.
        // После него в графе идёт только пост-обработка контуров сущностей в отдельную цель.
        LevelRenderEvents.END_MAIN.register(ResonatorRenderer::onAfterLevel);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onLogout(client));
    }

    private static void onExtractRenderState(LevelExtractionContext context) {
        long now = System.nanoTime();
        var level = context.level();
        if (!active(pulse, level, now, 4)) pulse = null;
        double guidanceDuration = guidance == null ? 8 : Math.max(8, Math.max(3, (guidance.range + 3) / 16.0) + 4);
        if (!active(guidance, level, now, guidanceDuration)) guidance = null;
        FrameScans frameScans = null;
        if (OritechClientConfig.visualEffects.get() != OritechClientConfig.VisualEffects.NONE && (pulse != null || guidance != null)) {
            frameScans = new FrameScans(pulse, guidance, now);
        }
        context.levelState().setData(FRAME_SCANS, frameScans);
    }

    private static void onLogout(Minecraft client) {
        pulse = null;
        guidance = null;
        pipelineFailed = false;
        // Порт: GPU-буфер закрываем только в потоке рендера (DISCONNECT может прийти не из него).
        if (RenderSystem.isOnRenderThread()) closeUniforms();
        else client.execute(ResonatorRenderer::closeUniforms);
    }

    private static void closeUniforms() {
        if (uniforms != null) {
            uniforms.close();
            uniforms = null;
        }
    }

    private static void onAfterLevel(LevelRenderContext context) {
        var scans = context.levelState().getData(FRAME_SCANS);
        if (scans == null) {
            closeUniforms();
            return;
        }
        var pipeline = compiledPipeline();
        if (pipeline == null) return;
        if (uniforms == null)
            uniforms = new MappableRingBuffer(() -> "Oritech resonator", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 128);
        if (scans.pulse != null) draw(context, pipeline, scans.pulse, scans.now, true);
        if (scans.guidance != null) draw(context, pipeline, scans.guidance, scans.now, false);
    }

    // Порт: в 26.3 пайплайн компилируется лениво (PipelineCache) — при ошибке шейдера getCompiledPipeline бросает
    // исключение; берём nullable-вариант и один раз пишем в лог вместо вылета посреди кадра.
    private static CompiledRenderPipeline compiledPipeline() {
        if (pipelineFailed) return null;
        try {
            var compiled = RenderSystem.getCompiledPipelineNullable(PIPELINE);
            if (compiled != null) return compiled;
            Oritech.LOGGER.warn("Oritech resonator: pipeline {} failed to compile, scan effect disabled", PIPELINE.getLocation());
        } catch (RuntimeException e) {
            Oritech.LOGGER.warn("Oritech resonator: pipeline {} failed to compile, scan effect disabled", PIPELINE.getLocation(), e);
        }
        pipelineFailed = true;
        return null;
    }

    private static boolean active(Scan scan, ClientLevel level, long now, double seconds) {
        return scan != null && scan.level == level && now - scan.startedAt < seconds * 1_000_000_000L;
    }

    private static void draw(LevelRenderContext context, CompiledRenderPipeline pipeline, Scan scan, long now, boolean searching) {
        // Порт: Minecraft.getMainRenderTarget() в 26.3 нет — главная цель берётся у GameRenderer.
        var target = context.gameRenderer().mainRenderTarget();
        var depthView = target.getDepthTextureView();
        if (depthView == null) return;
        var camera = context.levelState().cameraRenderState;
        var relativeOrigin = scan.origin.subtract(camera.pos);
        var horizontalDirection = new Vec3(scan.direction.x, 0, scan.direction.z).normalize();
        // Vertical targets have no horizontal bearing; keep the ribbon math defined.
        if (horizontalDirection.lengthSqr() < 0.001) horizontalDirection = new Vec3(1, 0, 0);
        float age = (now - scan.startedAt) / 1_000_000_000f;
        // Порт: CommandEncoder.mapBuffer убран — буфер отображается напрямую (GpuBuffer.map), как в ванильном PostPass.
        // Порт: getModelViewMatrix() события NeoForge → viewRotationMatrix камеры (её же ваниль кладёт в стек model-view).
        try (var mapped = uniforms.currentBuffer().map(false, true)) {
            Std140Builder.intoBuffer(mapped.data())
                    .putMat4f(new Matrix4f(camera.viewRotationMatrix).invert())
                    .putVec4(new Vector4f((float) relativeOrigin.x, (float) relativeOrigin.y, (float) relativeOrigin.z, age))
                    .putVec4(new Vector4f((float) horizontalDirection.x, (float) horizontalDirection.z, scan.range, searching ? 1 : 0))
                    .putVec4(new Vector4f(((scan.color >> 16) & 255) / 255f, ((scan.color >> 8) & 255) / 255f, (scan.color & 255) / 255f, scan.horizontalRange))
                    .putVec4(new Vector4f((float) scan.direction.x, (float) scan.direction.y, (float) scan.direction.z, 0));
        }
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        // Depth is sampled, never attached to this pass: no read/write feedback or depth changes.
        try (var pass = encoder.createRenderPass(() -> "Oritech resonator", target.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("ScanData", uniforms.currentBuffer());
            pass.setUniform("DepthSampler", depthView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            // Порт: draw(first, count) → draw(vertexCount, instanceCount, firstVertex, firstInstance).
            pass.draw(3, 1, 0, 0);
        }
        uniforms.rotate();
    }
}
