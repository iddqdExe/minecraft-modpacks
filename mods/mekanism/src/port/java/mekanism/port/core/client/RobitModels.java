package mekanism.port.core.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mekanism.api.robit.RobitSkin;
import mekanism.client.ModelUtil;
import mekanism.common.Mekanism;
import mekanism.common.registries.MekanismRobitSkins;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.resources.Identifier;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Обработка исходных моделей и скинов предмета Robit в атласе блоков Fabric. */
public final class RobitModels {
    private static final Identifier BASE = Mekanism.rl("robit/robit");
    private static final Map<Identifier, ExtraModelKey<RobitModels>> MODELS = new HashMap<>();
    private final Map<Identifier, BakeResult> skins = new HashMap<>();
    private final java.util.function.Function<Identifier, BakeResult> bake;

    private RobitModels(java.util.function.Function<Identifier, BakeResult> bake) {
        this.bake = bake;
    }

    public static void register() {
        for (String id : List.of("robit/robit", "robit/robit_allay")) {
            Identifier model = Mekanism.rl(id);
            MODELS.put(model, ExtraModelKey.create(model::toString));
        }
        ModelLoadingPlugin.register(context -> MODELS.forEach((id, key) ->
              context.addModel(key, new SimpleUnbakedExtraModel<>(id, (resolved, baker) -> new RobitModels(texture -> {
                  var slots = ModelUtil.makeTextureSlots(resolved, "robit", texture.withPrefix("entity/robit/"));
                  var quads = resolved.getTopGeometry().bake(slots, baker, BlockModelRotation.IDENTITY, resolved);
                  var material = baker.materials().resolveSlot(slots, "robit", resolved);
                  return new BakeResult(List.of(new SimpleModelWrapper(quads, resolved.getTopAmbientOcclusion(), material)));
              })))));
    }

    private static BakeResult baked(Identifier model, Identifier texture) {
        var key = MODELS.getOrDefault(model, MODELS.get(BASE));
        var current = Minecraft.getInstance().getModelManager().getModel(key);
        return current.skins.computeIfAbsent(texture, current.bake);
    }

    public static BakeResult getBaked(RobitSkin skin, @Nullable Identifier texture) {
        return baked(skin.customModel(), texture == null ? MekanismRobitSkins.BASE_SKIN_TEXTURE : texture);
    }

    public static Vector3fc[] getExtents() {
        var part = baked(BASE, MekanismRobitSkins.BASE_SKIN_TEXTURE).model().getFirst();
        return CuboidItemModelWrapper.computeExtents(part.getQuads(null));
    }

    public record BakeResult(List<BlockStateModelPart> model) {}
}
