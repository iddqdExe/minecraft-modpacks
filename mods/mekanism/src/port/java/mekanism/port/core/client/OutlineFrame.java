package mekanism.port.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import mekanism.client.render.RenderTickHandler;
import mekanism.client.render.outline.MekanismOutlineFeatureRender;
import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Подготовка контуров на этапе извлечения. В проход рендера попадают только данные кадра. */
public record OutlineFrame(ClientLevel getLevel, BlockHitResult getHitResult, LevelRenderState getLevelRenderState,
                           List<Renderer> renderers) {
    private static final RenderStateDataKey<List<Renderer>> KEY = RenderStateDataKey.create();

    public interface Renderer {
        boolean render(BlockOutlineRenderState state, SubmitNodeCollector collector, PoseStack pose, LevelRenderState level);
    }

    public BlockPos getBlockPos() { return getHitResult.getBlockPos(); }
    public BlockState getBlockState() { return getLevel.getBlockState(getBlockPos()); }
    public CollisionContext getCollisionContext() { return CollisionContext.of(net.minecraft.client.Minecraft.getInstance().player); }
    public boolean isHighContrast() { return getLevelRenderState.blockOutlineRenderState.highContrast(); }
    public void addCustomRenderer(Renderer renderer) { renderers.add(renderer); }

    static void register(RenderTickHandler handler) {
        FeatureRendererRegistry.register(MekanismOutlineFeatureRender.TYPE, MekanismOutlineFeatureRender::new);
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            var state = context.levelState();
            if (state.blockOutlineRenderState != null && hit instanceof BlockHitResult block) {
                var frame = new OutlineFrame(context.level(), block, state, new ArrayList<>());
                handler.onBlockHover(frame);
                state.setData(KEY, List.copyOf(frame.renderers));
            }
        });
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> {
            boolean vanilla = true;
            for (var renderer : context.levelState().getDataOrDefault(KEY, List.of())) {
                if (renderer.render(outline, context.submitNodeCollector(), context.poseStack(), context.levelState())) vanilla = false;
            }
            return vanilla;
        });
    }
}
