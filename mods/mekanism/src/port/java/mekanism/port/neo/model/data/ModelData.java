package mekanism.port.neo.model.data;

import java.util.Map;
import net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.jspecify.annotations.Nullable;

/** Пакет данных модели для Fabric RenderDataBlockEntity. */
public final class ModelData {
    public static final ModelData EMPTY = new ModelData(Map.of());
    private final Map<ModelProperty<?>, Object> values;

    private ModelData(Map<ModelProperty<?>, Object> values) {
        this.values = values;
    }

    public static <T> ModelData of(ModelProperty<T> key, T value) {
        return new ModelData(Map.of(key, value));
    }

    @SuppressWarnings("unchecked")
    public <T> @Nullable T get(ModelProperty<T> key) {
        return (T) values.get(key);
    }

    public static ModelData at(BlockGetter level, BlockPos pos) {
        Object data = ((FabricBlockGetter) level).getBlockEntityRenderData(pos);
        return data instanceof ModelData model ? model : EMPTY;
    }
}
