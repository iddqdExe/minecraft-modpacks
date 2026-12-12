package rearth.oritech.client.renderers;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import rearth.oritech.Oritech;
import rearth.oritech.util.CollisionShapes;

public class MachineOutlineRenderer {

    // Порт: NeoForge клал колбэк в BlockOutlineRenderState через addCustomRenderer; в Fabric
    // извлечённые данные (только позиция и форма, без уровня) кладём в LevelRenderState.
    private static final RenderStateDataKey<MachineOutline> OUTLINE_DATA = RenderStateDataKey.create(() -> Oritech.id("machine_outline").toString());

    private record MachineOutline(BlockPos origin, VoxelShape shape) {}

    // Порт: ExtractBlockOutlineRenderStateEvent NeoForge → AFTER_BLOCK_OUTLINE_EXTRACTION (извлечение)
    // + BEFORE_BLOCK_OUTLINE (отрисовка, false отменяет ванильную рамку). Выход из мира не нужен: состояния нет.
    public static void register() {
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register(MachineOutlineRenderer::onExtractBlockOutline);
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(MachineOutlineRenderer::onBeforeBlockOutline);
    }

    private static void onExtractBlockOutline(LevelExtractionContext context, HitResult hitResult) {
        var levelState = context.levelState();
        levelState.setData(OUTLINE_DATA, null);

        // Порт: событие NeoForge срабатывало только когда ваниль строит рамку блока;
        // в Fabric признак тот же — ваниль заполнила blockOutlineRenderState.
        var vanillaOutline = levelState.blockOutlineRenderState;
        if (vanillaOutline == null) return;

        var level = context.level();
        var blockPos = vanillaOutline.pos();
        // Cores and door helper blocks all resolve to the same model anchor.
        var controllerPos = CollisionShapes.getControllerPos(level.getBlockState(blockPos), level, blockPos);
        var state = level.getBlockState(controllerPos);

        var outline = CollisionShapes.getOutlineShape(state);
        if (outline == null || outline.isEmpty()) return;

        // Capture only extracted geometry/position, not the level: rendering can happen after extraction.
        levelState.setData(OUTLINE_DATA, new MachineOutline(controllerPos.immutable(), outline));
    }

    private static boolean onBeforeBlockOutline(LevelRenderContext context, BlockOutlineRenderState renderState) {
        var data = context.levelState().getData(OUTLINE_DATA);
        if (data == null) return true;

        var camera = context.levelState().cameraRenderState.pos;
        var origin = data.origin();
        var poseStack = context.poseStack();
        var collector = context.submitNodeCollector();

        poseStack.pushPose();
        poseStack.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);

        // Match vanilla's colors, line width and accessibility outline instead of drawing through walls.
        // Порт: в 26.3 ваниль рисует рамку один раз через submitShapeOutline (флаг isTranslucent сам выбирает фазу),
        // а не дважды (непрозрачный и прозрачный проход), как колбэк NeoForge; повторяем LevelRenderer.submitBlockOutline.
        if (renderState.highContrast()) {
            collector.submitShapeOutline(poseStack, data.shape(), RenderTypes.secondaryBlockOutline(),
                    ARGB.black(255), 7f, renderState.isTranslucent());
        }

        var color = renderState.highContrast() ? -11010079 : ARGB.black(102);
        // Порт: в 26.3 обычная рамка — linesTranslucent / linesTranslucentNoDepthWrite (при OIT), а не lines().
        var renderType = renderState.highContrast()
                ? RenderTypes.linesDepthBias()
                : context.gameRenderer().useImprovedTransparency()
                ? RenderTypes.linesTranslucentNoDepthWrite()
                : RenderTypes.linesTranslucent();
        var width = context.gameRenderer().gameRenderState().windowRenderState.appropriateLineWidth;
        collector.submitShapeOutline(poseStack, data.shape(), renderType, color, width, renderState.isTranslucent());

        poseStack.popPose();

        // Suppress the local vanilla outline.
        return false;
    }
}
