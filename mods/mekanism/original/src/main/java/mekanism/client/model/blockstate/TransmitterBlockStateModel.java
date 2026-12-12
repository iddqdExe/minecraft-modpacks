package mekanism.client.model.blockstate;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import mekanism.client.model.data.TransmitterModelData;
import mekanism.client.model.data.TransmitterModelData.VisualConnectionStatus;
import mekanism.common.Mekanism;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.util.EnumUtils;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import mekanism.port.neo.client.model.DynamicBlockStateModel;
import mekanism.port.core.client.TransmitterGeometry.Parts;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import mekanism.port.neo.model.data.ModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class TransmitterBlockStateModel implements DynamicBlockStateModel {

    public static final Set<String> ALL_PART_GROUPS = Direction.stream()
          .flatMap(direction -> VisualConnectionStatus.VALUES.stream()
                .map(connectionType -> getPartName(direction, connectionType))
          )
          .collect(Collectors.toSet());

    private final PartStorage baseParts;
    @Nullable
    private final PartStorage glassParts;
    private final Material.Baked particleMaterial;
    private final int materialFlags;

    private TransmitterBlockStateModel(PartStorage baseParts, @Nullable PartStorage glassParts, Material.Baked particleMaterial, int materialFlags) {
        this.baseParts = baseParts;
        this.glassParts = glassParts;
        this.particleMaterial = particleMaterial;
        this.materialFlags = materialFlags;
    }

    private static void addPart(PartStorage partTable, List<BlockStateModelPart> partsList, Direction side, VisualConnectionStatus connectionType) {
        BlockStateModelPart modelPart = partTable.get(side, connectionType);
        if (modelPart != null) {
            partsList.add(modelPart);
        }
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        ModelData modelData = level == null ? ModelData.EMPTY : ModelData.at(level, pos);
        TransmitterModelData transmitterModelData = modelData.get(TileEntityTransmitter.TRANSMITTER_PROPERTY);

        //Fallback to all none if no data
        if (transmitterModelData == null) {
            for (Direction direction : EnumUtils.DIRECTIONS) {
                addPart(baseParts, parts, direction, VisualConnectionStatus.NONE);
            }
            return;
        }

        boolean needsGlass = glassParts != null && transmitterModelData.getHasColor();

        for (int i = 0; i < EnumUtils.DIRECTIONS.length; i++) {
            Direction direction = EnumUtils.DIRECTIONS[i];
            VisualConnectionStatus connectionType = transmitterModelData.getConnectionType(i);
            addPart(baseParts, parts, direction, connectionType);
            //Skip rendering the glass if we don't actually have any glass, or we don't have a color for it:
            if (needsGlass) {
                addPart(Objects.requireNonNull(glassParts), parts, direction, connectionType);
            }
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return particleMaterial;
    }

    @BakedQuad.MaterialFlags
    @Override
    public int materialFlags() {
        return materialFlags;
    }

    private static String getPartName(Direction side, VisualConnectionStatus connectionType) {
        return side.getSerializedName() + connectionType.partName();
    }

    public static class Unbaked implements CustomUnbakedBlockStateModel {

        public static final Identifier ID = Mekanism.rl("special/transmitter");
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
              Variant.MAP_CODEC.forGetter(Unbaked::base),
              Identifier.CODEC.optionalFieldOf("glass").forGetter(Unbaked::glass),
              Codec.BOOL.optionalFieldOf("hideContiguousJoin", true).forGetter(Unbaked::hideContiguousJoin)
        ).apply(inst, Unbaked::new));

        private final Variant base;
        @Nullable
        private final Identifier glass;
        private final boolean hideContiguousJoin;

        public Unbaked(Variant base, Optional<Identifier> glass, boolean hideContiguousJoin) {
            this.base = base;
            this.glass = glass.orElse(null);
            this.hideContiguousJoin = hideContiguousJoin;
        }

        public Variant base() {
            return base;
        }

        @Nullable
        public Optional<Identifier> glass() {
            return Optional.ofNullable(glass);
        }

        public boolean hideContiguousJoin() {
            return hideContiguousJoin;
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }

        @Override
        public TransmitterBlockStateModel bake(ModelBaker modelBakery) {
            ResolvedModel baseModel = modelBakery.getModel(base.modelLocation());
            ResolvedModel glassModel = glass == null ? null : modelBakery.getModel(glass);
            PartStorage baseParts = new PartStorage(hideContiguousJoin);
            PartStorage glassParts = glassModel == null ? null : new PartStorage(hideContiguousJoin);
            int materialFlags = 0;
            ModelState modelState = base.modelState().asModelState();
            // Геометрия выбирает исходную группу OBJ по состоянию запекания.
            for (VisualConnectionStatus connectionType : VisualConnectionStatus.VALUES) {
                if (!hideContiguousJoin && (connectionType == VisualConnectionStatus.NONE_CONTIGUOUS || connectionType == VisualConnectionStatus.NONE_CONTIGUOUS_ROTATED)) {
                    continue; //skip as this model doesn't want it and its model data shouldn't contain it
                }
                boolean contiguous = connectionType == VisualConnectionStatus.NONE_CONTIGUOUS || connectionType == VisualConnectionStatus.NONE_CONTIGUOUS_ROTATED;
                for (Direction direction : EnumUtils.DIRECTIONS) {
                    Transformation transform = modelState.transformation();
                    if (connectionType == VisualConnectionStatus.NONE_CONTIGUOUS_ROTATED) {
                        transform = transform.compose(makeIconStatusTransform(direction));
                    }
                    var part = new Parts(Set.of(getPartName(direction, connectionType)), contiguous, transform);

                    BlockStateModelPart baked = bakePart(modelBakery, baseModel, part);
                    materialFlags |= baked.materialFlags();
                    baseParts.put(direction, connectionType, baked);

                    //if we have glass, bake that
                    if (glassModel != null) {
                        baked = bakePart(modelBakery, glassModel, part);
                        glassParts.put(direction, connectionType, baked);
                        materialFlags |= baked.materialFlags();
                    }
                }
            }

            return new TransmitterBlockStateModel(baseParts, glassParts, baseModel.resolveParticleMaterial(baseModel.getTopTextureSlots(), modelBakery), materialFlags);
        }

        private static BlockStateModelPart bakePart(ModelBaker baker, ResolvedModel model, Parts part) {
            var slots = model.getTopTextureSlots();
            var quads = model.getTopGeometry().bake(slots, baker, part, model);
            return new SimpleModelWrapper(quads, model.getTopAmbientOcclusion(), model.resolveParticleMaterial(slots, baker));
        }

        private static Transformation makeIconStatusTransform(Direction direction) {
            Vector3f vecForDirection = direction.getUnitVec3f().mul(-1, new Vector3f());
            Quaternionf quaternion = new Quaternionf().setAngleAxis(VisualConnectionStatus.CONTIGUOUS_ROTATION, vecForDirection.x, vecForDirection.y, vecForDirection.z);
            return new Transformation(null, quaternion, null, null);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(base.modelLocation());
            if (glass != null) {
                resolver.markDependency(glass);
            }
        }
    }

    private static class PartStorage {

        private final BlockStateModelPart[][] parts;

        private PartStorage(boolean hideContiguousJoin) {
            int connections = hideContiguousJoin ? VisualConnectionStatus.VALUES.size() : ConnectionType.VALUES.size();
            parts = new BlockStateModelPart[EnumUtils.DIRECTIONS.length][connections];
        }

        public void put(Direction direction, VisualConnectionStatus status, BlockStateModelPart part) {
            parts[direction.ordinal()][status.ordinal()] = part;
        }

        @Nullable//technically, but shouldn't be in practice
        public BlockStateModelPart get(Direction direction, VisualConnectionStatus status) {
            return parts[direction.ordinal()][status.ordinal()];
        }
    }
}
