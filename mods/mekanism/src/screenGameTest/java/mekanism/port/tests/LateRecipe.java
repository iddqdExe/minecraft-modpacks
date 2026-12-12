package mekanism.port.tests;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import mekanism.api.recipes.basic.BasicCrushingRecipe;
import mekanism.api.recipes.book.CrushingBookCategory;
import mekanism.api.recipes.book.CrushingBookCategory.CrushingBookInfo;
import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.storage.LevelResource;

/** Сериализатор обеим сторонам известен с запуска, а первый рецепт появляется во время игры. */
public final class LateRecipe implements ModInitializer {
    private static final Identifier ID = Identifier.parse("fixture:late_crushing");
    private static final ResourceKey<Recipe<?>> KEY = ResourceKey.create(Registries.RECIPE, ID);
    private static final RecipeSerializer<BasicCrushingRecipe> SERIALIZER =
            MekanismRecipeSerializer.<CrushingBookCategory, CrushingBookInfo, BasicCrushingRecipe>itemToItem(
                    (common, book, input, xp, output) -> new BasicCrushingRecipe(common, book, input, xp, output) {
                        @Override public RecipeSerializer<BasicCrushingRecipe> getSerializer() { return SERIALIZER; }
                    }, CrushingBookInfo.MAP_CODEC, CrushingBookInfo.STREAM_CODEC);
    private static final AtomicBoolean REJECT = new AtomicBoolean();
    private static final AtomicReference<Boolean> RESULT = new AtomicReference<>();

    @Override public void onInitialize() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ID, SERIALIZER);
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(ID, (ResourceManagerReloadListener) resources -> {
            if (REJECT.getAndSet(false)) throw new IllegalStateException("Проверка отмены перезагрузки");
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> RESULT.set(success));
    }

    static void check(ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection) {
        var player = context.computeOnClient(c -> c.player);
        var before = server.computeOnServer(s -> s.getRecipeManager());
        var alloy = ResourceKey.create(Registries.RECIPE, Identifier.parse("mekanism:metallurgic_infusing/alloy/infused"));
        if (context.computeOnClient(c -> c.level.recipeAccess().getSynchronizedRecipes().get(alloy) == null)) {
            throw new AssertionError("Нет исходных рецептов при входе");
        }
        if (RecipeSyncImpl.isSynced(SERIALIZER) || server.computeOnServer(s -> before.byKey(KEY).isPresent())
                || context.computeOnClient(c -> c.level.recipeAccess().getSynchronizedRecipes().get(KEY) != null)) {
            throw new AssertionError("Сериализатор уже использовался до /reload");
        }
        var pack = server.computeOnServer(s -> s.getWorldPath(LevelResource.DATAPACK_DIR)).resolve("late_recipe");
        var recipe = pack.resolve("data/fixture/recipe/late_crushing.json");
        try {
            Files.createDirectories(recipe.getParent());
            Files.writeString(pack.resolve("pack.mcmeta"), """
                    {"pack":{"description":"Проверка смены рецептов","min_format":119,"max_format":130}}
                    """);
            Files.writeString(recipe, """
                    {"type":"fixture:late_crushing","category":"building",
                     "input":{"ingredient":"minecraft:stone"},"output":{"id":"minecraft:gravel"}}
                    """);
            try {
                reload(server, false);
                if (server.computeOnServer(s -> s.getRecipeManager() != before) || RecipeSyncImpl.isSynced(SERIALIZER)
                        || context.computeOnClient(c -> c.level.recipeAccess().getSynchronizedRecipes().get(KEY) != null)) {
                    throw new AssertionError("Отменённая перезагрузка опубликовала изменения");
                }
                reload(server, true);
                connection.waitForClientboundPackets();
                if (server.computeOnServer(s -> s.getRecipeManager().byKey(KEY).isEmpty())) throw new AssertionError("Нет рецепта на сервере");
                context.runOnClient(client -> {
                    var holder = client.level.recipeAccess().getSynchronizedRecipes().get(KEY);
                    if (client.player != player || holder == null || holder.value().getSerializer() != SERIALIZER) {
                        throw new AssertionError("Клиент не получил " + ID + " на открытом соединении");
                    }
                    System.out.println("Mekanism: клиент получил " + ID + " без переподключения");
                });
            } finally {
                Files.deleteIfExists(recipe);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void reload(TestDedicatedServerContext server, boolean success) {
        RESULT.set(null);
        REJECT.set(!success);
        server.runCommand("reload");
        server.waitFor(s -> RESULT.get() != null, 600);
        if (RESULT.get() != success) throw new AssertionError("Результат /reload: " + RESULT.get());
    }
}
