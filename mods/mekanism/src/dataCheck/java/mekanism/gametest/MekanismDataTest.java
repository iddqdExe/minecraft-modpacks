package mekanism.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.datamaps.IMekanismDataMapTypes;
import mekanism.api.datamaps.MekaSuitAbsorption;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.damagesource.DamageTypes;
import mekanism.common.recipe.MekanismRecipeType;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class MekanismDataTest {
    @GameTest(maxTicks = 2000)
    public void completeDataPack(GameTestHelper test) throws IOException {
        var server = test.getLevel().getServer();
        var before = server.getRecipeManager();
        verifyLoaded(test);
        var reloaded = new AtomicReference<Boolean>();
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((current, resources, success) -> {
            if (current == server) reloaded.set(success);
        });
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "reload");
        test.startSequence().thenWaitUntil(() -> test.assertTrue(reloaded.get() != null, "Ожидается /reload"))
                .thenExecute(() -> {
                    test.assertTrue(reloaded.get() && before != server.getRecipeManager(), "Не обновлены серверные рецепты");
                    try {
                        verifyLoaded(test);
                    } catch (IOException e) {
                        throw test.assertionException(e.toString());
                    }
                }).thenSucceed();
    }

    private static void verifyLoaded(GameTestHelper test) throws IOException {
        var level = test.getLevel();
        var registries = level.registryAccess();
        test.assertTrue(ChemicalResource.EMPTY.typeHolder() == registries.getOrThrow(ChemicalIds.EMPTY), "Устаревший holder пустого химиката");
        var absorption = IMekanismDataMapTypes.INSTANCE.mekaSuitAbsorption().get(registries.getOrThrow(DamageTypes.SONIC_BOOM));
        test.assertValueEqual(new MekaSuitAbsorption(0.75F), absorption, "Серверная data map поглощения урона");
        var recipes = level.recipeAccess().getRecipes().stream().map(recipe -> recipe.id().identifier().toString()).collect(Collectors.toSet());
        var advancements = level.getServer().getAdvancements().getAllAdvancements().stream().map(adv -> adv.id().toString()).collect(Collectors.toSet());
        check("recipe", recipes, 1968);
        check("advancement", advancements, 2063);
        test.assertFalse(MekanismRecipeType.checkIncompleteRecipes(level.getServer()), "Неполные рецепты Mekanism, см. журнал тегов");
    }

    private static void check(String type, Set<String> loaded, int count) throws IOException {
        var expected = new TreeSet<String>();
        for (String line : Files.readAllLines(Path.of(System.getProperty("mekanism.test.resources")))) {
            String[] row = line.split("\\t");
            if (row[5].startsWith("data/mekanism/" + type + "/")) expected.add(row[1]);
        }
        if (expected.size() != count) throw new AssertionError(type + " — неверный манифест " + expected.size());
        expected.removeAll(loaded);
        if (!expected.isEmpty()) throw new AssertionError(type + " — не загружено " + expected.size() + " " + expected);
    }
}
