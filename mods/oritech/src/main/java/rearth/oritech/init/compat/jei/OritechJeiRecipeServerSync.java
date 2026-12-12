package rearth.oritech.init.compat.jei;

import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import rearth.oritech.init.recipes.RecipeContent;

import java.util.List;

/**
 * Рецепты Oritech, которые показывает JEI, отправляются клиенту.
 * Порт: в NeoForge — OnDatapackSyncEvent.sendRecipes по типам; в Fabric синхронизация идёт
 * по сериализаторам (RecipeSynchronization), у каждого типа Oritech свой сериализатор.
 */
public final class OritechJeiRecipeServerSync {

    private OritechJeiRecipeServerSync() {
    }

    /** Вызывать из инициализатора мода после регистрации рецептов. */
    public static void register() {
        for (var type : List.of(
                RecipeContent.PULVERIZER.get(),
                RecipeContent.FRAGMENT_FORGE.get(),
                RecipeContent.ASSEMBLER.get(),
                RecipeContent.REFINERY.get(),
                RecipeContent.FOUNDRY.get(),
                RecipeContent.CENTRIFUGE.get(),
                RecipeContent.CENTRIFUGE_FLUID.get(),
                RecipeContent.ATOMIC_FORGE.get(),
                RecipeContent.BIO_GENERATOR.get(),
                RecipeContent.FUEL_GENERATOR.get(),
                RecipeContent.LAVA_GENERATOR.get(),
                RecipeContent.STEAM_ENGINE.get(),
                RecipeContent.BEDROCK_EXTRACTOR.get(),
                RecipeContent.PARTICLE_COLLISION.get(),
                RecipeContent.INDUSTRIAL_CHILLER.get(),
                RecipeContent.REACTOR.get(),
                RecipeContent.LASER.get()
        )) {
            RecipeSynchronization.synchronizeRecipeSerializer(RecipeContent.GetSerializerByType(type));
        }
    }
}
