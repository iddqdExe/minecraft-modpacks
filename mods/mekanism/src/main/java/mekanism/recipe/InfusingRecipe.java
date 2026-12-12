package mekanism.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record InfusingRecipe(ItemInput input, ChemicalInput chemicalInput, ItemStackTemplate output,
                             boolean perTickUsage, float experience, String group, String category) implements MekRecipe {
    public static final MapCodec<InfusingRecipe> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            ItemInput.CODEC.fieldOf("item_input").forGetter(InfusingRecipe::input),
            ChemicalInput.CODEC.fieldOf("chemical_input").forGetter(InfusingRecipe::chemicalInput),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(InfusingRecipe::output),
            Codec.BOOL.fieldOf("per_tick_usage").forGetter(InfusingRecipe::perTickUsage),
            ExtraCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("experience", 0F).forGetter(InfusingRecipe::experience),
            Codec.STRING.optionalFieldOf("group", "").forGetter(InfusingRecipe::group),
            Codec.STRING.optionalFieldOf("category", "").forGetter(InfusingRecipe::category)
    ).apply(builder, InfusingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> STREAM_CODEC = StreamCodec.composite(
            ItemInput.STREAM_CODEC, InfusingRecipe::input,
            ChemicalInput.STREAM_CODEC, InfusingRecipe::chemicalInput,
            ItemStackTemplate.STREAM_CODEC, InfusingRecipe::output,
            ByteBufCodecs.BOOL, InfusingRecipe::perTickUsage,
            ByteBufCodecs.FLOAT, InfusingRecipe::experience,
            ByteBufCodecs.STRING_UTF8, InfusingRecipe::group,
            ByteBufCodecs.STRING_UTF8, InfusingRecipe::category, InfusingRecipe::new);

    public int chemicalAmount() {
        return chemicalInput.amount();
    }

    @Override
    public boolean matches(MekInput inv, Level level) {
        if (inv.isEmpty()) return false;
        if (!(inv.probe() && inv.item().isEmpty()) && !MekRecipe.super.matches(inv, level)) return false;
        if (inv.chemical().isEmpty()) return inv.probe();
        return (inv.probe() || inv.chemical().amount() >= chemicalAmount())
                && chemicalInput.ingredient().contains(inv.chemical().resource().typeHolder());
    }

    @Override
    public ItemStack assemble(MekInput inv) {
        return output.create();
    }

    @Override
    public RecipeSerializer<InfusingRecipe> getSerializer() {
        return MekRecipes.INFUSING_SERIALIZER;
    }

    @Override
    public RecipeType<InfusingRecipe> getType() {
        return MekRecipes.INFUSING;
    }
}
