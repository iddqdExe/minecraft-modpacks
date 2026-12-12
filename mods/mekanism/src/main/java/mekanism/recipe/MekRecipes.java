package mekanism.recipe;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class MekRecipes {
    public static final RecipeType<InfusingRecipe> INFUSING = type("metallurgic_infusing");
    public static final RecipeType<ChemicalConversion> CHEMICAL_CONVERSION = type("chemical_conversion");
    public static final RecipeType<EnergyConversion> ENERGY_CONVERSION = type("energy_conversion");
    static final RecipeSerializer<InfusingRecipe> INFUSING_SERIALIZER =
            new RecipeSerializer<>(InfusingRecipe.CODEC, InfusingRecipe.STREAM_CODEC);
    static final RecipeSerializer<ChemicalConversion> CHEMICAL_SERIALIZER =
            new RecipeSerializer<>(ChemicalConversion.CODEC, ChemicalConversion.STREAM_CODEC);
    static final RecipeSerializer<EnergyConversion> ENERGY_SERIALIZER =
            new RecipeSerializer<>(EnergyConversion.CODEC, EnergyConversion.STREAM_CODEC);

    private MekRecipes() {}

    private static <T extends MekRecipe> RecipeType<T> type(String path) {
        return new RecipeType<>() {
            @Override
            public String toString() {
                return "mekanism:" + path;
            }
        };
    }

    private static <T extends MekRecipe> void register(RecipeType<T> type, RecipeSerializer<T> serializer) {
        Registry.register(BuiltInRegistries.RECIPE_TYPE, type.toString(), type);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, type.toString(), serializer);
        RecipeSynchronization.synchronizeRecipeSerializer(serializer);
    }

    public static void register() {
        DynamicRegistries.registerSynced(Chemical.KEY, Chemical.CODEC);
        register(INFUSING, INFUSING_SERIALIZER);
        register(CHEMICAL_CONVERSION, CHEMICAL_SERIALIZER);
        register(ENERGY_CONVERSION, ENERGY_SERIALIZER);
    }

    // После /reload и при смене мира используем актуальный менеджер и его порядок рецептов.
    private static <T extends MekRecipe> @Nullable RecipeHolder<T> find(Level level, RecipeType<T> type, MekInput input) {
        if (input.isEmpty()) return null;
        if (level instanceof ServerLevel server) {
            return server.recipeAccess().getRecipeFor(type, input, server).orElse(null);
        }
        return level.recipeAccess().getSynchronizedRecipes().getFirstMatch(type, input, level).orElse(null);
    }

    /** Проверка типа содержимого, в том числе когда второй слот пока пуст. */
    public static boolean accepts(Level level, ItemStack item, ChemicalResource chemical) {
        return find(level, INFUSING, MekInput.probe(item, chemical)) != null;
    }

    /** Для запуска ищем сразу по полной порции, включая перекрывающиеся рецепты датапаков. */
    public static @Nullable RecipeHolder<InfusingRecipe> infusing(Level level, ItemStack item, ChemicalStack chemical) {
        if (item.isEmpty() || chemical.isEmpty()) return null;
        return find(level, INFUSING, new MekInput(item, chemical));
    }

    public static @Nullable ChemicalConversion chemical(Level level, ItemStack item) {
        var recipe = find(level, CHEMICAL_CONVERSION, MekInput.probe(item, ChemicalResource.EMPTY));
        return recipe == null ? null : recipe.value();
    }

    public static @Nullable EnergyConversion energy(Level level, ItemStack item) {
        var recipe = find(level, ENERGY_CONVERSION, MekInput.probe(item, ChemicalResource.EMPTY));
        return recipe == null ? null : recipe.value();
    }
}
