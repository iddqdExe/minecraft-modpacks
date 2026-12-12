package mekanism.api.chemical;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;

/** Запись реестра мира mekanism:chemical. Сериализаторы базовой химии и пигментов из 10.8.0. */
public sealed interface Chemical {
    ResourceKey<Registry<Chemical>> KEY = ResourceKey.createRegistryKey(Identifier.parse("mekanism:chemical"));
    ResourceKey<Chemical> EMPTY = ResourceKey.create(KEY, Identifier.parse("mekanism:empty"));

    Codec<Chemical> CODEC = Codec.STRING.validate(type -> switch (type) {
        case "mekanism:basic", "mekanism:enum_color_pigment" -> DataResult.success(type);
        default -> DataResult.error(() -> "Unknown chemical type " + type);
    }).dispatch("type", chemical -> chemical instanceof Pigment ? "mekanism:enum_color_pigment" : "mekanism:basic",
            type -> type.equals("mekanism:basic") ? Basic.CODEC : Pigment.CODEC);

    Identifier icon();
    int tint();
    int lightLevel();

    default int colorRepresentation() {
        return tint();
    }

    record Basic(Identifier icon, int tint, int colorRepresentation, int lightLevel) implements Chemical {
        static final MapCodec<Basic> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Identifier.CODEC.fieldOf("icon").forGetter(Basic::icon),
                ExtraCodecs.STRING_ARGB_COLOR.fieldOf("tint").forGetter(Basic::tint),
                ExtraCodecs.STRING_ARGB_COLOR.optionalFieldOf("color_representation").forGetter(value ->
                        value.tint == value.colorRepresentation ? Optional.empty() : Optional.of(value.colorRepresentation)),
                Codec.intRange(0, 15).optionalFieldOf("light_level", 0).forGetter(Basic::lightLevel)
        ).apply(builder, (icon, tint, color, light) -> new Basic(icon, tint, color.orElse(tint), light)));
    }

    record Pigment(Identifier icon, String color, int lightLevel) implements Chemical {
        // Цвета EnumColor привязаны к именам красителей, включая два дополнительных оттенка Mekanism.
        private static final Map<String, Integer> COLORS = Map.ofEntries(
                Map.entry("black", 0x404040), Map.entry("blue", 0x366BD0), Map.entry("green", 0x59C15F),
                Map.entry("cyan", 0x00F3D0), Map.entry("dark_red", 0xC9071F), Map.entry("purple", 0xA460D9),
                Map.entry("orange", 0xFFA160), Map.entry("light_gray", 0xCFCFCF), Map.entry("gray", 0x7A7A7A),
                Map.entry("light_blue", 0x559EFF), Map.entry("lime", 0x75FF89), Map.entry("aqua", 0x30FFF9),
                Map.entry("red", 0xFF383C), Map.entry("magenta", 0xD55ECB), Map.entry("yellow", 0xFFDD4F),
                Map.entry("white", 0xFFFFFF), Map.entry("brown", 0xA17649), Map.entry("pink", 0xFFBCC4)
        );
        static final MapCodec<Pigment> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Identifier.CODEC.optionalFieldOf("icon", Identifier.parse("mekanism:mek_chemical/pigment/base"))
                        .forGetter(Pigment::icon),
                Codec.STRING.validate(name -> COLORS.containsKey(name) ? DataResult.success(name)
                        : DataResult.error(() -> "Unknown pigment " + name)).fieldOf("color").forGetter(Pigment::color),
                Codec.intRange(0, 15).optionalFieldOf("light_level", 0).forGetter(Pigment::lightLevel)
        ).apply(builder, Pigment::new));

        @Override
        public int tint() {
            return 0xFF000000 | COLORS.get(color);
        }
    }
}
