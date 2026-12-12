package mekanism.generators.gametest;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.tile.TileEntityGasGenerator;
import mekanism.port.neo.transfer.transaction.Transaction;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import mekanism.api.MekanismRegistries;
import mekanism.api.datamaps.IMekanismDataMapTypes;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.registries.MekanismItems;
import mekanism.generators.common.registries.GeneratorsModules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

public class GeneratorsDataTests {
    @GameTest(maxTicks = 2000)
    public void completeDataPack(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var before = server.getRecipeManager();
        verify(test);
        var pos = new BlockPos(1, 1, 1);
        var block = GeneratorsBlocks.GAS_BURNING_GENERATOR.get();
        test.setBlock(pos, block);
        var tile = test.getBlockEntity(pos, TileEntityGasGenerator.class);
        tile.applyComponentsFromItemStack(new ItemStack(block));
        var tank = tile.getFuelTank();
        var fuel = ChemicalResource.of(test.getLevel().registryAccess().getOrThrow(ChemicalIds.ETHENE));
        try (var tx = Transaction.openRoot()) {
            test.assertValueEqual(tank.insert(fuel, 900, tx, AutomationType.EXTERNAL), 900, "Начальная заправка");
            tx.commit();
        }
        var pack = new FuelPack(server);
        var energy = tile.energyContainer();
        var remainder = new AtomicReference<Long>();
        test.startSequence()
              .thenWaitUntil(() -> test.assertTrue(tile.getUsed() > 1, "Нет выработки до перезагрузки"))
              .thenExecute(() -> pack.reload("""
                    {"values":{"mekanism:ethene":{"energy":17,"maxBurnPerTick":1}}}
                    """))
              .thenWaitUntil(() -> pack.ready(test))
              .thenExecute(() -> {
                  test.assertTrue(before != server.getRecipeManager(), "Не обновлены рецепты");
                  verify(test);
                  test.assertValueEqual(fuel.getFuel(test.getLevel().registryAccess()).energyDensity(), 17, "Плотность по карте");
                  energy.setEnergy(0, null);
              })
              .thenExecuteAfter(1, () -> {
                  test.assertValueEqual(tile.getUsed(), 1, "Новый предел расхода");
                  test.assertValueEqual(energy.getAmountAsLong(), 17L, "Новая выработка");
                  test.assertValueEqual(tile.getGeneratedLastTick(), 17, "Выработка для меню");
                  pack.reload("""
                        {"values":{},"remove":["mekanism:ethene"]}
                        """);
              })
              .thenWaitUntil(() -> pack.ready(test))
              .thenExecute(() -> {
                  test.assertTrue(fuel.getFuel(test.getLevel().registryAccess()) == null, "Этилен остался в карте");
                  test.assertFalse(tank.isEmpty(), "Нет остатка газа");
                  remainder.set(tank.amountAsLong());
                  energy.setEnergy(0, null);
              })
              .thenExecuteAfter(5, () -> {
                  test.assertValueEqual(tile.getUsed(), 0, "Расход удалённого топлива");
                  test.assertValueEqual(tank.amountAsLong(), remainder.get(), "Остаток газа");
                  test.assertValueEqual(energy.getAmountAsLong(), 0L, "Энергия удалённого топлива");
                  pack.reload("""
                        {"values":{}}
                        """);
              })
              .thenWaitUntil(() -> pack.ready(test))
              .thenWaitUntil(() -> test.assertTrue(tile.getUsed() > 1, "Не восстановилась исходная выработка"))
              .thenExecute(() -> {
                  var restored = fuel.getFuel(test.getLevel().registryAccess());
                  test.assertTrue(restored != null, "Не восстановлена запись этилена");
                  test.assertValueEqual(restored.energyDensity(), 8, "Исходная плотность этилена");
                  test.assertValueEqual(restored.maxBurnPerTick(), 10, "Исходный предел расхода");
                  test.assertValueEqual(tile.getGeneratedLastTick(), tile.getUsed() * 8, "Выработка после восстановления");
              })
              .thenSucceed();
    }

    private static class FuelPack {
        private final MinecraftServer server;
        private final Path file;
        private final AtomicReference<Boolean> success = new AtomicReference<>();

        FuelPack(MinecraftServer server) {
            this.server = server;
            try {
                var root = Files.createTempDirectory(server.getWorldPath(LevelResource.DATAPACK_DIR), "generators-");
                int format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA).major();
                Files.writeString(root.resolve("pack.mcmeta"), """
                      {"pack":{"description":"Проверка топлива","min_format":%d,"max_format":%d}}
                      """.formatted(format, format));
                file = root.resolve("data/mekanism/data_maps/mekanism/chemical/chemical_attribute_fuel.json");
                Files.createDirectories(file.getParent());
                ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
                    if (stopped == server) {
                        try (var entries = Files.walk(root)) {
                            for (var entry : entries.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(entry);
                        } catch (IOException e) {
                            throw new java.io.UncheckedIOException(e);
                        }
                    }
                });
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((current, resources, ok) -> {
                if (current == server) success.set(ok);
            });
        }

        void reload(String json) {
            try {
                Files.writeString(file, json);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            success.set(null);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "reload");
        }

        void ready(GameTestHelper test) {
            test.assertTrue(success.compareAndSet(Boolean.TRUE, null), "Не завершена перезагрузка пакета топлива");
        }
    }

    private static void verify(GameTestHelper test) {
        var level = test.getLevel();
        var access = level.registryAccess();
        var recipes = level.recipeAccess().getRecipes().stream().map(r -> r.id().identifier()).collect(Collectors.toSet());
        var advancements = level.getServer().getAdvancements().getAllAdvancements().stream().map(a -> a.id()).collect(Collectors.toSet());
        var root = FabricLoader.getInstance().getModContainer("mekanismgenerators").orElseThrow().findPath("data").orElseThrow();
        int recipeCount = 0, advancementCount = 0, tags = 0, loot = 0, chemicals = 0;
        try (var files = Files.walk(root)) {
            for (var file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String[] parts = root.relativize(file).toString().replace('\\', '/').replaceFirst("\\.json$", "").split("/", 3);
                var id = Identifier.fromNamespaceAndPath(parts[0], parts[2]);
                switch (parts[1]) {
                    case "recipe" -> {
                        test.assertTrue(recipes.contains(id), "Нет рецепта " + id);
                        recipeCount++;
                    }
                    case "advancement" -> {
                        test.assertTrue(advancements.contains(id), "Нет достижения " + id);
                        advancementCount++;
                    }
                    case "loot_table" -> {
                        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
                        test.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Нет таблицы " + id);
                        loot++;
                    }
                    case "mekanism" -> {
                        var key = MekanismRegistries.Keys.CHEMICAL;
                        access.lookupOrThrow(key).getOrThrow(ResourceKey.create(key, id.withPath(parts[2].substring("chemical/".length()))));
                        chemicals++;
                    }
                    case "damage_type" -> access.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id));
                    case "tags" -> {
                        String[] path = parts[2].replaceFirst("^mekanism/chemical/", "chemical/").split("/", 2);
                        var tag = id.withPath(path[1]);
                        String json = Files.readString(file);
                        switch (path[0]) {
                            case "chemical" -> verifyTag(test, MekanismRegistries.Keys.CHEMICAL, tag, json);
                            case "block" -> verifyTag(test, Registries.BLOCK, tag, json);
                            case "item" -> verifyTag(test, Registries.ITEM, tag, json);
                            case "fluid" -> verifyTag(test, Registries.FLUID, tag, json);
                            case "damage_type" -> verifyTag(test, Registries.DAMAGE_TYPE, tag, json);
                            case "data_component_type" -> verifyTag(test, Registries.DATA_COMPONENT_TYPE, tag, json);
                            default -> throw test.assertionException(file.toString());
                        }
                        tags++;
                    }
                    case "data_maps" -> {
                        var modules = IMekanismDataMapTypes.INSTANCE.supportedModules();
                        test.assertTrue(modules.get(MekanismItems.MEKASUIT_HELMET.getDelegate()).stream().anyMatch(
                              m -> m.value() == GeneratorsModules.SOLAR_RECHARGING_UNIT.get()), "Нет солнечного модуля");
                        test.assertTrue(modules.get(MekanismItems.MEKASUIT_PANTS.getDelegate()).stream().anyMatch(
                              m -> m.value() == GeneratorsModules.GEOTHERMAL_GENERATOR_UNIT.get()), "Нет геотермального модуля");
                    }
                    default -> throw test.assertionException(file.toString());
                }
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        test.assertValueEqual(recipeCount, 35, "Рецепты");
        test.assertValueEqual(advancementCount, 39, "Достижения");
        test.assertValueEqual(tags, 49, "Теги");
        test.assertValueEqual(loot, 24, "Таблицы добычи");
        test.assertValueEqual(chemicals, 3, "Химикаты");
        test.assertFalse(MekanismRecipeType.checkIncompleteRecipes(level.getServer()), "Неполные рецепты");
    }

    private static <T> void verifyTag(GameTestHelper test, ResourceKey<? extends Registry<T>> key, Identifier id, String json) {
        var registry = test.getLevel().registryAccess().lookupOrThrow(key);
        var tag = registry.getOrThrow(TagKey.create(key, id));
        test.assertTrue(tag.size() > 0, "Пустой тег " + id);
        for (var entry : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("values")) {
            String name = entry.getAsString();
            if (name.startsWith("#")) {
                var nested = registry.getOrThrow(TagKey.create(key, Identifier.parse(name.substring(1))));
                test.assertTrue(nested.size() > 0 && nested.stream().allMatch(tag::contains), id + " не включает " + name);
            } else {
                test.assertTrue(tag.contains(registry.getOrThrow(ResourceKey.create(key, Identifier.parse(name)))), id + " не включает " + name);
            }
        }
    }
}
