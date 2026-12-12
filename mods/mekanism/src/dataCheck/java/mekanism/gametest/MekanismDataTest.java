package mekanism.gametest;

import io.netty.buffer.Unpooled;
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
import mekanism.api.datamaps.chemical.attribute.ChemicalFuel;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.port.core.RecipeSerializersPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl;
import net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwarePreparedRecipe;
import net.fabricmc.fabric.mixin.recipe.sync.RecipeManagerAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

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
        // В плоском мире нет гарантии появления моба, который загрузит обе перегрузки EnchantmentHelper.
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var efficiency = registries.getOrThrow(Enchantments.EFFICIENCY);
        pick.enchant(efficiency, 2);
        test.assertValueEqual(2, EnchantmentHelper.getItemEnchantmentLevel(efficiency, pick), "Уровень зачарования");
        test.assertTrue(ChemicalResource.EMPTY.typeHolder() == registries.getOrThrow(ChemicalIds.EMPTY), "Устаревший holder пустого химиката");
        var absorption = IMekanismDataMapTypes.INSTANCE.mekaSuitAbsorption().get(registries.getOrThrow(DamageTypes.SONIC_BOOM));
        test.assertValueEqual(new MekaSuitAbsorption(0.75F), absorption, "Серверная data map поглощения урона");
        var fuel = IMekanismDataMapTypes.INSTANCE.chemicalFuel().get(registries.getOrThrow(ChemicalIds.HYDROGEN));
        test.assertValueEqual(new ChemicalFuel(10, 2), fuel, "Слой с ошибкой частично изменил водород");
        var manager = level.getServer().getRecipeManager();
        var prepared = (SyncedSerializerAwarePreparedRecipe) ((RecipeManagerAccessor) manager).getRecipes();
        var packet = RecipeSerializersPayload.from(manager.getRecipes());
        var buffer = Unpooled.buffer();
        try {
            RecipeSerializersPayload.CODEC.encode(buffer, packet);
            test.assertValueEqual(packet, RecipeSerializersPayload.CODEC.decode(buffer), "Список сериализаторов");
        } finally {
            buffer.release();
        }
        var expected = new TreeSet<net.minecraft.resources.Identifier>();
        for (var holder : manager.getRecipes()) {
            var type = holder.value().getType();
            if (type == RecipeType.CRAFTING || type == RecipeType.SMELTING || type instanceof MekanismRecipeType<?, ?, ?, ?, ?>) {
                var serializer = holder.value().getSerializer();
                expected.add(BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer));
                test.assertTrue(RecipeSyncImpl.isSynced(serializer)
                        && prepared.fabric_getRecipesBySyncedSerializer(serializer).contains(holder), "Нет в синхронизации " + holder.id());
            }
        }
        test.assertValueEqual(java.util.List.copyOf(expected), packet.serializers(), "Точный набор сериализаторов по типу рецепта");
        System.out.println("Mekanism synced serializers=" + expected.size() + " thread=" + Thread.currentThread().getName());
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
