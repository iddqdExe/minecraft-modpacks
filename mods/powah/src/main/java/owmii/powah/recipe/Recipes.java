package owmii.powah.recipe;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import owmii.powah.Powah;
import owmii.powah.block.energizing.EnergizingRecipe;
import owmii.powah.lib.registry.Registrar;

public class Recipes {
    public static final Registrar<RecipeSerializer<?>> DR_SERIALIZER = Registrar.create(BuiltInRegistries.RECIPE_SERIALIZER, Powah.MOD_ID);
    public static final Registrar<RecipeType<?>> DR_TYPE = Registrar.create(BuiltInRegistries.RECIPE_TYPE, Powah.MOD_ID);

    public static final Supplier<RecipeSerializer<EnergizingRecipe>> ENERGIZING_SERIALIZER = DR_SERIALIZER.register("energizing",
            () -> new RecipeSerializer<>(EnergizingRecipe.CODEC, EnergizingRecipe.STREAM_CODEC));

    public static final Supplier<RecipeType<EnergizingRecipe>> ENERGIZING = DR_TYPE.register("energizing", () -> new RecipeType<>() {
        public String toString() {
            return EnergizingRecipe.ID.toString();
        }
    });
}
