package mekanism.client.render.transmitter;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import mekanism.client.ModelUtil;
import mekanism.common.Mekanism;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.util.EnumUtils;
import com.mojang.math.Transformation;
import mekanism.port.core.client.TransmitterGeometry.Parts;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

public class TransmitterContentsManager {

    //TODO - 26.3: Evaluate if we want to change any of the properties defined in the model
    private static final Identifier MODEL_LOCATION = Mekanism.rl("transmitter_contents");
    private static final ExtraModelKey<TransmitterContentsManager> KEY = ExtraModelKey.create(MODEL_LOCATION::toString);

    public static TransmitterContentsManager get() {
        return Minecraft.getInstance().getModelManager().getModel(KEY);
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> context.addModel(KEY, new SimpleUnbakedExtraModel<>(MODEL_LOCATION, TransmitterContentsManager::new)));
    }

    private final Table<Identifier, Integer, List<BlockStateModelPart>> bakedCache = HashBasedTable.create();
    private final BlockStateModelPart missingModelPart;
    private final List<BlockStateModelPart> bakedMissingModel;
    private final ResolvedModel resolved;
    private final ModelBaker modelBaker;

    private TransmitterContentsManager(ResolvedModel resolvedModel, ModelBaker modelBaker) {
        this.resolved = Objects.requireNonNull(resolvedModel);
        this.missingModelPart = modelBaker.missingBlockModelPart();
        this.bakedMissingModel = Collections.singletonList(this.missingModelPart);
        this.modelBaker = modelBaker;
    }

    public List<BlockStateModelPart> getBaked(ConnectionType[] connectionTypes, Identifier texture) {
        int key = CacheKey.pack(connectionTypes);
        if (key == 0) {
            return Collections.emptyList();
        }
        List<BlockStateModelPart> cached = bakedCache.get(texture, key);
        if (cached == null) {
            Set<String> connections = new HashSet<>(EnumUtils.DIRECTIONS.length);
            for (Direction side : EnumUtils.DIRECTIONS) {
                String sideName = side.getSerializedName();
                ConnectionType connectionType = connectionTypes[side.ordinal()];
                if (connectionType != null) connections.add(sideName + connectionType.name());
            }
            cached = bake(texture, new Parts(connections, false, Transformation.IDENTITY));
            bakedCache.put(texture, key, cached);
        }
        return cached;
    }

    private List<BlockStateModelPart> bake(Identifier texture, Parts sideContext) {
        try {
            TextureSlots textureSlots = ModelUtil.makeTextureSlots(resolved, "contents", texture);
            QuadCollection quadCollection = resolved.getTopGeometry().bake(textureSlots, modelBaker, sideContext, resolved);
            //we don't intend to use the particle, so no point resolving it
            BlockStateModelPart bakedModel = new SimpleModelWrapper(quadCollection, resolved.getTopAmbientOcclusion(), missingModelPart.particleMaterial());
            return Collections.singletonList(bakedModel);
        } catch (Exception e) {
            Mekanism.logger.error("Unable to bake Transmitter Contents model due to exception", e);
            return bakedMissingModel;
        }
    }

    private static class CacheKey {

        private static final int BITS_PER_STATE = 4; //nb: only 3 used (values 0-5)
        private static final int INDEX_MASK = 0xF;

        static int pack(ConnectionType[] types) {
            int key = 0;
            for (int i = 0; i < types.length; i++) {
                ConnectionType type = types[i];
                int index = type == null ? 0 : type.ordinal() + 1;
                key |= (index & INDEX_MASK) << (BITS_PER_STATE * i);
            }
            return key;
        }
    }
}