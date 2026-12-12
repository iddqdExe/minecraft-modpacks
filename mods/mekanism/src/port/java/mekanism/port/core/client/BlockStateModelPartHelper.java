package mekanism.port.core.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/** Дополнительная модель Fabric. После перезагрузки ресурса получаем части новой модели. */
public final class BlockStateModelPartHelper {
    private final ExtraModelKey<BlockStateModel> key;
    private BlockStateModel previous;
    private List<BlockStateModelPart> parts = List.of();

    public BlockStateModelPartHelper(Identifier id) {
        key = ExtraModelKey.create(id::toString);
        ModelLoadingPlugin.register(context -> context.addModel(key, SimpleUnbakedExtraModel.blockStateModel(id)));
    }

    private BlockStateModel current() {
        return Minecraft.getInstance().getModelManager().getModel(key);
    }

    public List<BlockStateModelPart> getBakedModel() {
        var model = current();
        if (model != previous) {
            var loaded = new ArrayList<BlockStateModelPart>();
            model.collectParts(RandomSource.create(0), loaded);
            parts = List.copyOf(loaded);
            previous = model;
        }
        return parts;
    }

    public boolean isBlockTranslucent() {
        return current().hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT);
    }
}
