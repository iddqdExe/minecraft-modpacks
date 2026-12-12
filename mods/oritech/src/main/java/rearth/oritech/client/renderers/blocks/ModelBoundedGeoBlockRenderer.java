package rearth.oritech.client.renderers.blocks;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A GeckoLib block renderer that uses the model's visible bounds for frustum culling.
 * GeckoLib loads these values from the geo model but does not apply them to block
 * entity renderers itself.
 */
// Порт: в NeoForge класс переопределял getRenderBoundingBox (расширение NeoForge) по visible_bounds модели.
// В ванили 26.3 у рендереров блок-сущностей нет отсечения по рамке — только по видимости секции и дальности,
// поэтому рамка не вычисляется; класс оставлен общим предком рендереров машин (сигнатура конструктора прежняя).
public class ModelBoundedGeoBlockRenderer<T extends BlockEntity & GeoAnimatable, R extends BlockEntityRenderState & GeoRenderState>
        extends GeoBlockRenderer<T, R> {

    protected ModelBoundedGeoBlockRenderer(BlockEntityRendererProvider.Context context, GeoModel<T> model, String modelPath) {
        super(context, model);
    }
}
