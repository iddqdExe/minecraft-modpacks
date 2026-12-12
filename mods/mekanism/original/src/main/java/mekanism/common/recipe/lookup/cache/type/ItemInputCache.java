package mekanism.common.recipe.lookup.cache.type;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import mekanism.port.neo.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

public class ItemInputCache<RECIPE extends MekanismRecipe<?, ?, ?>> extends ComponentSensitiveInputCache<Item, ItemStack, ItemStackIngredient, RECIPE> {

    @Override
    public boolean mapInputs(RecipeHolder<RECIPE> recipeHolder, ItemStackIngredient inputIngredient) {
        return mapIngredient(recipeHolder, inputIngredient.ingredient().ingredient());
    }

    private boolean mapIngredient(RecipeHolder<RECIPE> recipeHolder, Ingredient input) {
        // Fabric не раскрывает дочерние условия составного ингредиента. Если
        // нужно проверить компоненты, оставляем исходную проверку complexRecipes.
        if (input.requiresTesting()) {
            return true;
        }
        for (Holder<Item> item : input.items().toList()) {
            addInputCache(item, recipeHolder);
        }
        return false;
    }

    @Override
    public boolean isEmpty(@Nullable TypedInstance<Item> input) {
        return switch (input) {
            case ItemStack stack -> stack.isEmpty();
            case ItemResource resource -> resource.isEmpty();
            case null -> true;
            default -> false;
        };
    }
}
