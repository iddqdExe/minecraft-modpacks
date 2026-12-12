package rearth.oritech.client.ui.render;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import rearth.oritech.client.renderers.util.RenderHelpers;

/**
 * Renders block models and block entities into the GUI picture-in-picture target.
 */
public class BlockPreviewPipRenderer extends PictureInPictureRenderer<BlockPreviewRenderState> {
    private BlockPreviewRenderState cachedState;
    private Object cachedModel;
    private Object resolvedModels;
    private final Map<BlockState, PreviewBlockModel> models = new HashMap<>();
    // Порт: в 26.3 у Minecraft нет getBlockModelResolver(); резолвер без состояния (держит только ModelManager),
    // поэтому заводим свой экземпляр.
    private BlockModelResolver blockModelResolver;

    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

    // Порт: в 26.3 у PictureInPictureRenderer нет параметра BufferSource — конструктор без аргументов.
    public BlockPreviewPipRenderer() {
        super();
    }

    @Override
    public Class<BlockPreviewRenderState> getRenderStateClass() {
        return BlockPreviewRenderState.class;
    }

    @Override
    protected boolean textureIsReadyToBlit(BlockPreviewRenderState state) {
        var previous = cachedState;
        return state.cacheTexture() && previous != null
                && state.blocks().equals(previous.blocks())
                && state.rotationX() == previous.rotationX() && state.rotationY() == previous.rotationY()
                && state.centerX() == previous.centerX() && state.centerY() == previous.centerY()
                && state.centerZ() == previous.centerZ() && state.scale() == previous.scale()
                && cachedModel == Minecraft.getInstance().getModelManager().getBlockModelSet();
    }

    // Порт: в 26.3 базовый класс сам передаёт SubmitNodeCollector (свой SubmitNodeStorage) и после renderToTexture
    // сам вызывает prepareFrame + renderAllFeatures, поэтому FeatureRenderDispatcher здесь не используется.
    @Override
    protected void renderToTexture(BlockPreviewRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodes) {
        var minecraft = Minecraft.getInstance();
        var modelSet = minecraft.getModelManager().getBlockModelSet();
        if (resolvedModels != modelSet) {
            models.clear();
            resolvedModels = modelSet;
        }
        if (blockModelResolver == null) blockModelResolver = new BlockModelResolver(minecraft.getModelManager());

        // Порт: GameRenderer#getLighting() в 26.3 называется lighting()
        minecraft.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_FLAT);

        // GUI coordinates point down and the PIP base transform flips depth.
        poseStack.mulPose(BlockPreviewRenderState.modelRotation(state.rotationX(), state.rotationY()));
        poseStack.translate(-state.centerX(), -state.centerY(), -state.centerZ());

        for (var entry : state.blocks()) {
            poseStack.pushPose();
            // Block models occupy [0, 1]; offsets describe block centers.
            poseStack.translate(
                    entry.offset().getX() - 0.5f,
                    entry.offset().getY() - 0.5f,
                    entry.offset().getZ() - 0.5f
            );
            if (entry.scale() != 1f) {
                poseStack.translate(0.5f, 0.5f, 0.5f);
                poseStack.scale(entry.scale(), entry.scale(), entry.scale());
                poseStack.translate(-0.5f, -0.5f, -0.5f);
            }

            if (entry.state().getRenderShape() != RenderShape.INVISIBLE) {
                var modelState = models.computeIfAbsent(entry.state(), block -> {
                    var model = new PreviewBlockModel();
                    blockModelResolver.update(model, block, DISPLAY_CONTEXT);
                    var worldModel = minecraft.getModelManager().getBlockStateModelSet().get(block);
                    // Athena's CTM loader lives in the world model; the GUI fallback only uses its particle texture.
                    if (worldModel.getClass().getPackageName().startsWith("earth.terrarium.athena.")) {
                        // Порт: вместо расширений NeoForge с уровнем (hasMaterialFlag/collectParts с BlockAndTintGetter.EMPTY)
                        // — ванильные варианты без уровня. Athena под Fabric отдаёт в collectParts несвязанные (базовые)
                        // квады CTM, то есть ту же картинку, что NeoForge-версия на пустом уровне.
                        var parts = model.setupUnlitModel(worldModel.hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT));
                        worldModel.collectParts(RandomSource.create(42), parts);
                    }
                    return model;
                });
                modelState.submit(poseStack, submitNodes, RenderHelpers.FULL_BRIGHT, entry.overlayCoords(), 0);
            }

            if (entry.entity() != null) {
                var dispatcher = minecraft.getBlockEntityRenderDispatcher();
                var renderer = dispatcher.getRenderer(entry.entity());
                // Порт: в 26.3 последний аргумент tryExtractRenderState — флаг «off-screen»; метод вернёт null, если он не
                // совпадает с renderer.shouldRenderOffScreen(). Передаём флаг самого рендерера, чтобы превью
                // рисовалось для любых блок-сущностей, как в оригинале.
                var blockEntityState = renderer == null ? null
                        : dispatcher.tryExtractRenderState(entry.entity(), state.partialTick(), null, renderer.shouldRenderOffScreen());
                if (blockEntityState != null) {
                    blockEntityState.lightCoords = RenderHelpers.FULL_BRIGHT;
                    if (blockEntityState instanceof GeoRenderState geo)
                        geo.addGeckolibData(DataTickets.PACKED_LIGHT, RenderHelpers.FULL_BRIGHT);
                    // Порт: GameRenderer#getGameRenderState() в 26.3 называется gameRenderState()
                    var cameraState = minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
                    dispatcher.submit(blockEntityState, poseStack, submitNodes, cameraState);
                }
            }
            poseStack.popPose();
        }

        for (var effect : state.effects()) effect.submit(poseStack, submitNodes);
        cachedState = state.cacheTexture() ? state : null;
        cachedModel = minecraft.getModelManager().getBlockModelSet();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "oritech_block_preview";
    }
}
