package mekanism.port.neo.common.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.minecraft.world.item.crafting.Ingredient;

/** Fabric сохраняет дочерние условия, включая ссылки на теги. */
public final class CompoundIngredient {
    private CompoundIngredient() {}

    public static Ingredient of(Ingredient... children) {
        return DefaultCustomIngredients.any(children);
    }
}
