package mekanism.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import mekanism.common.recipe.MekanismRecipeType;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class MekanismDataTest {
    @GameTest
    public void completeDataPack(GameTestHelper test) throws IOException {
        var level = test.getLevel();
        var recipes = level.recipeAccess().getRecipes().stream().map(recipe -> recipe.id().identifier().toString()).collect(Collectors.toSet());
        var advancements = level.getServer().getAdvancements().getAllAdvancements().stream().map(adv -> adv.id().toString()).collect(Collectors.toSet());
        check("recipe", recipes, 1968);
        check("advancement", advancements, 2063);
        test.assertFalse(MekanismRecipeType.checkIncompleteRecipes(level.getServer()), "Неполные рецепты Mekanism, см. журнал тегов");
        test.succeed();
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
