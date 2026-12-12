package mekanism.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public record EnergyConversion(ItemInput input, int output, float experience, String group) implements MekRecipe {
    public static final MapCodec<EnergyConversion> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            ItemInput.CODEC.fieldOf("input").forGetter(EnergyConversion::input),
            ExtraCodecs.POSITIVE_INT.fieldOf("output").forGetter(EnergyConversion::output),
            ExtraCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("experience", 0F).forGetter(EnergyConversion::experience),
            Codec.STRING.optionalFieldOf("group", "").forGetter(EnergyConversion::group)
    ).apply(builder, EnergyConversion::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnergyConversion> STREAM_CODEC = StreamCodec.composite(
            ItemInput.STREAM_CODEC, EnergyConversion::input,
            ByteBufCodecs.VAR_INT, EnergyConversion::output,
            ByteBufCodecs.FLOAT, EnergyConversion::experience,
            ByteBufCodecs.STRING_UTF8, EnergyConversion::group, EnergyConversion::new);

    public EnergyConversion {
        if (output < 1) throw new IllegalArgumentException("Invalid energy output " + output);
    }

    @Override
    public RecipeSerializer<EnergyConversion> getSerializer() {
        return MekRecipes.ENERGY_SERIALIZER;
    }

    @Override
    public RecipeType<EnergyConversion> getType() {
        return MekRecipes.ENERGY_CONVERSION;
    }
}
