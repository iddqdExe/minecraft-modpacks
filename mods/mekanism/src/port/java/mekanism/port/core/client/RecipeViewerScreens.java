package mekanism.port.core.client;

import org.jspecify.annotations.Nullable;

// Класс экрана сообщает только загруженный плагин. Без него переходы между меню остаются штатными.
public final class RecipeViewerScreens {
    private static @Nullable Class<?> recipes;

    private RecipeViewerScreens() {}

    public static void register(Class<?> type) {
        recipes = type;
    }

    public static boolean matches(@Nullable Object next) {
        return recipes != null && recipes.isInstance(next);
    }
}
