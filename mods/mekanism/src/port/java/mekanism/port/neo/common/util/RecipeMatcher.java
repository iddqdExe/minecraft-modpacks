package mekanism.port.neo.common.util;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/** Сопоставление ингредиентов слотам для бесформенных рецептов с пересекающимися тегами. */
public final class RecipeMatcher {
    private RecipeMatcher() {}

    public static <T> int @Nullable [] findMatches(List<T> slots, List<? extends Predicate<T>> ingredients) {
        int n = slots.size();
        if (n != ingredients.size()) return null;
        int[] bySlot = new int[n];
        Arrays.fill(bySlot, -1);
        for (int i = 0; i < n; i++) {
            if (!assign(i, slots, ingredients, bySlot, new boolean[n])) return null;
        }
        int[] byIngredient = new int[n];
        for (int i = 0; i < n; i++) byIngredient[bySlot[i]] = i;
        return byIngredient;
    }

    private static <T> boolean assign(int index, List<T> slots, List<? extends Predicate<T>> ingredients,
                                      int[] bySlot, boolean[] visited) {
        for (int slot = 0; slot < slots.size(); slot++) {
            if (!visited[slot] && ingredients.get(index).test(slots.get(slot))) {
                visited[slot] = true;
                if (bySlot[slot] < 0 || assign(bySlot[slot], slots, ingredients, bySlot, visited)) {
                    bySlot[slot] = index;
                    return true;
                }
            }
        }
        return false;
    }
}
