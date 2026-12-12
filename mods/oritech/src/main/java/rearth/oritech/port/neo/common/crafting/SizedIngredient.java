package rearth.oritech.port.neo.common.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Ингредиент с количеством, как SizedIngredient NeoForge. JSON: {"ingredient": ..., "count": n}. */
public record SizedIngredient(Ingredient ingredient, int count) {
    public static final MapCodec<SizedIngredient> NESTED_MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(SizedIngredient::ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(SizedIngredient::count)
    ).apply(instance, SizedIngredient::new));
    public static final Codec<SizedIngredient> NESTED_CODEC = NESTED_MAP_CODEC.codec();

    public boolean test(ItemStack stack) {
        return ingredient.test(stack) && stack.getCount() >= count;
    }
}
