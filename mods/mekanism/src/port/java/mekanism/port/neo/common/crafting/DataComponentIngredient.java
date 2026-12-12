package mekanism.port.neo.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

/** Для ингредиента из ItemStack оригинал проверяет только компоненты, перечисленные в патче. */
public final class DataComponentIngredient {
    private DataComponentIngredient() {}

    public static Ingredient of(DataComponentPatch patch, Holder<Item> item) {
        return DefaultCustomIngredients.components(Ingredient.of(HolderSet.direct(item)), patch);
    }
}
