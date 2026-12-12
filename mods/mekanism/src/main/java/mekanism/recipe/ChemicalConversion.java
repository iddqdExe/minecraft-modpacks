package mekanism.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public record ChemicalConversion(ItemInput input, ChemicalStack output, float experience, String group) implements MekRecipe {
    public static final MapCodec<ChemicalConversion> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            ItemInput.CODEC.fieldOf("input").forGetter(ChemicalConversion::input),
            ChemicalStack.CODEC.fieldOf("output").forGetter(ChemicalConversion::output),
            ExtraCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("experience", 0F).forGetter(ChemicalConversion::experience),
            Codec.STRING.optionalFieldOf("group", "").forGetter(ChemicalConversion::group)
    ).apply(builder, ChemicalConversion::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalConversion> STREAM_CODEC = StreamCodec.composite(
            ItemInput.STREAM_CODEC, ChemicalConversion::input,
            ChemicalStack.STREAM_CODEC, ChemicalConversion::output,
            ByteBufCodecs.FLOAT, ChemicalConversion::experience,
            ByteBufCodecs.STRING_UTF8, ChemicalConversion::group, ChemicalConversion::new);

    @Override
    public RecipeSerializer<ChemicalConversion> getSerializer() {
        return MekRecipes.CHEMICAL_SERIALIZER;
    }

    @Override
    public RecipeType<ChemicalConversion> getType() {
        return MekRecipes.CHEMICAL_CONVERSION;
    }
}
