package rearth.oritech.client.renderers.models;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import earth.terrarium.athena.api.client.models.AthenaModelAttributes;
import earth.terrarium.athena.api.client.models.AthenaModelType;
import earth.terrarium.athena.api.client.models.AthenaQuad;
import earth.terrarium.athena.api.client.models.AthenaSimpleModel;
import earth.terrarium.athena.api.client.utils.AppearanceAndTintGetter;
import earth.terrarium.athena.api.client.utils.CtmState;
import earth.terrarium.athena.api.client.utils.CtmUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import rearth.oritech.util.ColorableMachine.ColorVariant;
import rearth.oritech.util.PaintableBlock;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Athena's five-tile CTM layout with a separate material set for each paint color. */
// Порт: Athena 4.8.0 (26.3) строит модели кодеком вместо разбора JsonObject: поля блокстейта
// ("ctm_textures" и атрибуты оттенка/свечения) читает CODEC, тип регистрируется как TYPE.
// Базовый класс AthenaSimpleModel вместо прямой реализации AthenaBlockModel — как у моделей самой Athena.
public class ColoredConnectedBlockModel extends AthenaSimpleModel {

    public static final MapCodec<ColoredConnectedBlockModel> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CtmTextures.CODEC.fieldOf("ctm_textures").forGetter(model -> model.textures),
            AthenaModelAttributes.TINT_CODEC.forGetter(model -> model.attributes)
    ).apply(instance, ColoredConnectedBlockModel::new));

    /** Тип для FactoryManager.register(Oritech.id("colored_ctm"), TYPE). */
    public static final AthenaModelType TYPE = new AthenaModelType(CODEC);

    private final Int2ObjectMap<Material> materials = new Int2ObjectArrayMap<>();
    private final Map<ColorVariant, int[]> palettes = new EnumMap<>(ColorVariant.class);
    private final CtmTextures textures;
    private final AthenaModelAttributes attributes;

    public ColoredConnectedBlockModel(CtmTextures textures, AthenaModelAttributes attributes) {
        this.textures = textures;
        this.attributes = attributes;
        var ordered = textures.ordered();
        for (var color : ColorVariant.values()) {
            var palette = new int[ordered.length];
            for (int index = 0; index < ordered.length; index++) {
                var texture = ordered[index];
                if (color != ColorVariant.ORANGE) {
                    var path = texture.getPath();
                    texture = Identifier.fromNamespaceAndPath(texture.getNamespace(),
                            "block/colored/" + path.substring("block/".length()) + "_" + color.getSerializedName());
                }
                palette[index] = materials.size();
                materials.put(palette[index], new Material(texture));
            }
            palettes.put(color, palette);
        }
    }

    @Override
    public AthenaModelType type() {
        return TYPE;
    }

    @Override
    public List<AthenaQuad> getQuads(AppearanceAndTintGetter level, BlockState state, BlockPos pos, Direction direction) {
        // The breaking overlay asks for this model's geometry with an air state.
        if (!state.hasProperty(PaintableBlock.COLOR)) return quads(CtmState.ALL_FALSE, ColorVariant.ORANGE);
        if (CtmUtils.checkRelative(level, state, pos, direction)) return List.of();
        var connections = CtmState.from(level, state, pos, direction,
                CtmUtils.check(level, state, pos, direction, (self, other) ->
                        other.is(self.getBlock()) && other.getValue(PaintableBlock.COLOR) == self.getValue(PaintableBlock.COLOR)));
        return quads(connections, state.getValue(PaintableBlock.COLOR));
    }

    private List<AthenaQuad> quads(CtmState state, ColorVariant color) {
        var palette = palettes.get(color);
        if (state.allTrue()) return List.of(AthenaQuad.square(palette[1], 0));
        return List.of(
                new AthenaQuad(palette[CtmUtils.getTexture(state.up(), state.left(), state.upLeft())], 0, 0.5f, 1, 0.5f, Rotation.NONE, 0),
                new AthenaQuad(palette[CtmUtils.getTexture(state.up(), state.right(), state.upRight())], 0.5f, 1, 1, 0.5f, Rotation.NONE, 0),
                new AthenaQuad(palette[CtmUtils.getTexture(state.down(), state.left(), state.downLeft())], 0, 0.5f, 0.5f, 0, Rotation.NONE, 0),
                new AthenaQuad(palette[CtmUtils.getTexture(state.down(), state.right(), state.downRight())], 0.5f, 1, 0.5f, 0, Rotation.NONE, 0));
    }

    @Override
    public Map<Direction, List<AthenaQuad>> getDefaultQuads(Direction direction) {
        return direction == null ? Map.of() : Map.of(direction, quads(CtmState.ALL_FALSE, ColorVariant.ORANGE));
    }

    @Override
    public Int2ObjectMap<Material.Baked> getTextures(Function<Material, Material.Baked> getter) {
        var resolved = new Int2ObjectArrayMap<Material.Baked>();
        materials.forEach((index, material) -> resolved.put(index, getter.apply(material)));
        return resolved;
    }

    @Override
    public AthenaModelAttributes getAttributes() {
        return attributes;
    }

    /** Текстуры пяти плиток CTM из "ctm_textures"; порядок {@link #ordered()} совпадает с индексами палитры. */
    // Порт: раньше ключи читались из JsonObject в порядке particle, empty, center, vertical, horizontal.
    public record CtmTextures(Identifier particle, Identifier empty, Identifier center, Identifier vertical, Identifier horizontal) {
        public static final Codec<CtmTextures> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("particle").forGetter(CtmTextures::particle),
                Identifier.CODEC.fieldOf("empty").forGetter(CtmTextures::empty),
                Identifier.CODEC.fieldOf("center").forGetter(CtmTextures::center),
                Identifier.CODEC.fieldOf("vertical").forGetter(CtmTextures::vertical),
                Identifier.CODEC.fieldOf("horizontal").forGetter(CtmTextures::horizontal)
        ).apply(instance, CtmTextures::new));

        Identifier[] ordered() {
            return new Identifier[]{particle, empty, center, vertical, horizontal};
        }
    }
}
