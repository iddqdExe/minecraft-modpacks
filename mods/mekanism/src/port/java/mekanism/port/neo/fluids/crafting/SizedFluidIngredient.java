package mekanism.port.neo.fluids.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import mekanism.port.neo.fluids.FluidStack;

/** Жидкий ингредиент с количеством в mB, как SizedFluidIngredient NeoForge. JSON: {"ingredient": ..., "amount": n}. */
public record SizedFluidIngredient(FluidIngredient ingredient, int amount) {
    public static final Codec<SizedFluidIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FluidIngredient.CODEC.fieldOf("ingredient").forGetter(SizedFluidIngredient::ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("amount", 1000).forGetter(SizedFluidIngredient::amount)
    ).apply(instance, SizedFluidIngredient::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SizedFluidIngredient> STREAM_CODEC = StreamCodec.composite(
            FluidIngredient.STREAM_CODEC, SizedFluidIngredient::ingredient,
            ByteBufCodecs.VAR_INT, SizedFluidIngredient::amount,
            SizedFluidIngredient::new);

    public SizedFluidIngredient {
        if (amount < 1) throw new IllegalArgumentException("Invalid fluid amount " + amount);
    }

    public static SizedFluidIngredient of(Fluid fluid, int amount) {
        return new SizedFluidIngredient(FluidIngredient.of(fluid), amount);
    }

    /** Подходит ли жидкость и хватает ли её. */
    public boolean test(FluidStack stack) {
        return ingredient.test(stack) && stack.getAmount() >= amount;
    }
}
