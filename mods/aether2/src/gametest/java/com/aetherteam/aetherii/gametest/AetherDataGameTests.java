package com.aetherteam.aetherii.gametest;

import com.aetherteam.aetherii.AetherII;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.api.registries.AetherIIRegistries;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDataMaps;
import com.aetherteam.aetherii.data.resources.registries.AetherIIDimensions;
import com.aetherteam.aetherii.data.resources.registries.AetherIINoiseSettings;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.port.data.ServerDataConverter;
import com.aetherteam.aetherii.world.structure.pool.AetherPoolElement;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Сверка с alpha.4.2 на выделенном сервере без сторонних пакетов данных. */
public class AetherDataGameTests {
    private static ServerLevel isles(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(AetherIIDimensions.AETHER_HOLY_ISLES_LEVEL);
        helper.assertTrue(level != null, "Holy Isles не загружены");
        return level;
    }

    private static boolean aether(Identifier id) {
        return AetherII.MODID.equals(id.getNamespace());
    }

    private static <T> Stream<Holder.Reference<T>> entries(HolderLookup.Provider access, ResourceKey<Registry<T>> key) {
        return access.lookupOrThrow(key).listElements().filter(r -> aether(r.key().identifier()));
    }

    private static <T> void count(GameTestHelper helper, HolderLookup.Provider access, ResourceKey<Registry<T>> key, long expected) {
        helper.assertValueEqual(entries(access, key).count(), expected, key.identifier().toString());
    }

    // Хэши отсортированных ID из регистраций alpha.4.2, включая 577 предметов блоков.
    private static void verify(GameTestHelper helper, Registry<?> registry, int expected, String digest) {
        var ids = registry.keySet().stream().filter(AetherDataGameTests::aether).map(Identifier::getPath).sorted().toList();
        helper.assertValueEqual(ids.size(), expected, registry.key().toString());
        try {
            var bytes = String.join("\n", ids).getBytes(StandardCharsets.UTF_8);
            var actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            helper.assertValueEqual(actual, digest, registry.key() + " " + ids);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    @GameTest
    public void builtInRegistryIds(GameTestHelper helper) {
        verify(helper, BuiltInRegistries.BLOCK, 624, "aff6067eb4945451ddaab27b7944433d094d0531a2ee8e2ea65dd3e405374fb3");
        verify(helper, BuiltInRegistries.ITEM, 821, "6c1c4a1565afe11c76eed8a7c850e5ceb77be7f6077ec3d28d46d75de74b70bf");
        verify(helper, BuiltInRegistries.ENTITY_TYPE, 53, "387c7102ec5c7f36867f262f6683adfc621be315626153612c55225ce32308ba");
        verify(helper, BuiltInRegistries.MENU, 9, "1f5565b70f45cb1b1f9a1f107c9b4b3a7f0ec4333118b47b891a0c20e1108198");
        verify(helper, BuiltInRegistries.BLOCK_ENTITY_TYPE, 26, "4d41d73e463ae23db7667f037484c4b96b3d246b52197aebbf9255f861da949e");
        verify(helper, BuiltInRegistries.FLUID, 2, "9c19d2e8ea29c18cf83739c04926ff625e4ac1cdc93d43c91be37357ec94f018");
        verify(helper, BuiltInRegistries.SOUND_EVENT, 197, "694f5014843e5d6aaf63a4250aa8b1a55c8aef127aee60ded74ebb022a488d16");
        verify(helper, BuiltInRegistries.PARTICLE_TYPE, 40, "46796eed1c05cf1fa8e8792e9037b0df80a4879ab73e0219470cb55fb25c2072");
        verify(helper, BuiltInRegistries.MOB_EFFECT, 19, "f18ea9a40e7f6efa14521c852d5b98e027ac81a28aec4496e134d7bb40847728");
        verify(helper, BuiltInRegistries.RECIPE_TYPE, 9, "8e0506b4ff8c22d4086222bd351479b62e91349419b2280681b0ee73b24a024d");
        verify(helper, BuiltInRegistries.ATTRIBUTE, 38, "4427c801030067962e8bbd88a6f49b15406aef090d1e3a574f892b5082156043");
        verify(helper, BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE, 7, "d6ef7d0f7512e8570707b7748dffc148ba3529d53880d1d55487642cecf42b8c");
        verify(helper, BuiltInRegistries.RECIPE_SERIALIZER, 10, "2f00905eb068d5ca5bcdae33e4faaca32a9a380d0306c0437f99a4c33ba5a6c9");
        verify(helper, BuiltInRegistries.DATA_COMPONENT_TYPE, 21, "c6d595b0d2d6ca5401df33500166b1f57ae06846550367b5b1b1a5d14db519d9");
        helper.succeed();
    }

    @GameTest
    public void dynamicRegistries(GameTestHelper helper) {
        var access = isles(helper).registryAccess();
        count(helper, access, AetherIIRegistries.ITEM_REINFORCEMENT, 62);
        count(helper, access, AetherIIRegistries.REWARD_WRAPPER, 46);
        count(helper, access, AetherIIRegistries.BESTIARY_ENTRY, 32);
        count(helper, access, AetherIIRegistries.EFFECTS_ENTRY, 14);
        count(helper, access, AetherIIRegistries.GLITTERWING_VARIANT, 11);
        count(helper, access, AetherIIRegistries.SKYROOT_LIZARD_VARIANT, 10);
        count(helper, access, AetherIIRegistries.SHROUDWING_VARIANT, 6);
        count(helper, access, AetherIIRegistries.STYLE_DESIGN, 5);
        count(helper, access, AetherIIRegistries.STYLE_MATERIAL, 5);
        count(helper, access, AetherIIRegistries.EXPLORATION_ENTRY, 0);
        helper.succeed();
    }

    @GameTest
    public void holyIslesGenerator(GameTestHelper helper) {
        var level = isles(helper);
        var access = level.registryAccess();
        count(helper, access, Registries.FEATURE, 206);
        count(helper, access, Registries.PLACED_FEATURE, 152);
        count(helper, access, Registries.CARVER, 2);
        count(helper, access, Registries.NOISE, 14);
        count(helper, access, Registries.NOISE_SETTINGS, 1);
        count(helper, access, Registries.DENSITY_FUNCTION, 52);
        entries(access, Registries.PLACED_FEATURE).forEach(f ->
                helper.assertTrue(f.value().feature().isBound(), f.key().identifier().toString()));

        var source = level.getChunkSource();
        var generator = source.getGenerator();
        helper.assertTrue(generator instanceof NoiseBasedChunkGenerator noise && noise.stable(AetherIINoiseSettings.HOLY_ISLES),
                "Не применены настройки шума Holy Isles");
        helper.assertValueEqual(level.getMinY(), -32, "Нижняя граница измерения");
        helper.assertValueEqual(level.getHeight(), 416, "Высота измерения");
        helper.assertValueEqual(generator.getMinY(), 0, "Нижняя граница генерации");
        helper.assertValueEqual(generator.getGenDepth(), 384, "Высота генерации");
        helper.assertValueEqual(generator.getSeaLevel(), -64, "Уровень моря");
        var biomes = generator.getBiomeSource().possibleBiomes();
        helper.assertValueEqual(biomes.size(), 15, "Число биомов генератора");
        for (var biome : biomes) {
            var id = biome.unwrapKey().orElseThrow().identifier();
            helper.assertTrue(aether(id) && !id.getPath().equals("expanse"), "Лишний биом " + id);
        }

        // Для любого seed острова могут не пересекать выбранную колонку.
        var first = generator.getBaseColumn(-113, 217, level, source.randomState());
        var second = generator.getBaseColumn(-113, 217, level, source.randomState());
        for (int y = 0; y < generator.getGenDepth(); y++) {
            helper.assertValueEqual(first.getBlock(y), second.getBlock(y), "Повторная генерация при Y=" + y);
        }
        helper.succeed();
    }

    @GameTest
    public void biomeSpawns(GameTestHelper helper) {
        var access = isles(helper).registryAccess();
        count(helper, access, Registries.BIOME, 16);
        int spawns = 0;
        int weight = 0;
        int min = 0;
        int max = 0;
        for (var biome : entries(access, Registries.BIOME).toList()) {
            var attributes = biome.value().getAttributes();
            var name = biome.key().identifier().toString();
            helper.assertTrue(attributes.contains(EnvironmentAttributes.CREATURE_WORLD_GEN_SPAWN_PROBABILITY), name);
            var settings = attributes.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
            int before = spawns;
            for (var category : settings.definedCategories()) {
                for (var entry : settings.getMobsInCategory(category).unwrap()) {
                    spawns++;
                    weight += entry.weight();
                    min += entry.value().count().minInclusive();
                    max += entry.value().count().maxInclusive();
                }
            }
            helper.assertTrue(spawns > before, "Пустая таблица спавна " + name);
        }
        helper.assertValueEqual(spawns, 267, "Число записей спавна");
        helper.assertValueEqual(weight, 1098, "Сумма весов спавна");
        helper.assertValueEqual(min, 303, "Сумма минимумов размеров групп");
        helper.assertValueEqual(max, 483, "Сумма максимумов размеров групп");
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void structureTemplates(GameTestHelper helper) {
        var level = isles(helper);
        var access = level.registryAccess();
        count(helper, access, Registries.STRUCTURE, 18);
        count(helper, access, Registries.STRUCTURE_SET, 8);
        count(helper, access, Registries.TEMPLATE_POOL, 131);
        count(helper, access, Registries.PROCESSOR_LIST, 16);
        entries(access, Registries.STRUCTURE_SET).forEach(set -> {
            for (var entry : set.value().structures()) {
                helper.assertTrue(entry.structure().isBound(), set.key().identifier().toString());
            }
        });
        var manager = level.getStructureTemplateManager();
        var templates = manager.listTemplates().filter(AetherDataGameTests::aether).distinct().sorted().toList();
        helper.assertValueEqual(templates.size(), 298, "Число файлов NBT");
        // Распределяем работу DFU между тиками.
        int batch = 16;
        int tick = 1;
        for (int i = 0; i < templates.size(); i += batch) {
            var ids = templates.subList(i, Math.min(i + batch, templates.size()));
            helper.runAfterDelay(tick++, () -> {
                for (var id : ids) {
                    var template = manager.get(id);
                    helper.assertTrue(template.isPresent() && validSize(template.get().getSize()), "Повреждён шаблон " + id);
                }
            });
        }
        helper.runAfterDelay(tick, () -> {
            checkPoolReferences(helper, level);
            helper.succeed();
        });
    }

    private static boolean validSize(Vec3i size) {
        return size.getX() > 0 && size.getY() > 0 && size.getZ() > 0;
    }

    private static void checkPoolReferences(GameTestHelper helper, ServerLevel level) {
        var manager = level.getStructureTemplateManager();
        int linked = 0;
        int missing = 0;
        for (var pool : entries(level.registryAccess(), Registries.TEMPLATE_POOL).toList()) {
            var path = pool.key().identifier().getPath();
            helper.assertTrue(pool.value().getFallback().isBound(), path);
            for (var pair : pool.value().getTemplates()) {
                if (!(pair.getFirst() instanceof AetherPoolElement element)) continue;
                var size = element.getSize(manager, Rotation.NONE);
                if (path.matches("infected_guardian_tree/corridors/[a-e]-[a-e]_v")) {
                    // В оригинале отсутствуют все 15 шаблонов _v_01. Новые пропуски недопустимы.
                    helper.assertValueEqual(size, Vec3i.ZERO, path);
                    helper.assertTrue(element.getShuffledJigsawBlocks(manager, BlockPos.ZERO, Rotation.NONE,
                            RandomSource.create(0)).isEmpty(), path);
                    missing++;
                } else {
                    helper.assertTrue(validSize(size), "Пустая ссылка " + path + " → " + element);
                    linked++;
                }
            }
        }
        helper.assertValueEqual(linked, 278, "Ссылки на непустые шаблоны");
        helper.assertValueEqual(missing, 15, "Известные пустые варианты коридоров alpha.4.2");
    }

    @GameTest
    public void tagsRecipesAndLoot(GameTestHelper helper) {
        checkReloadableData(helper);
        helper.succeed();
    }

    // Запускать отдельно, так как перезагрузка меняет состояние всего сервера.
    @GameTest(manualOnly = true, maxTicks = 600)
    public void reloadServerData(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
        helper.succeedWhen(() -> {
            helper.assertTrue(reload.isDone(), "Ожидание перезагрузки данных");
            reload.join();
            checkReloadableData(helper);
        });
    }

    private static void checkReloadableData(GameTestHelper helper) {
        var level = isles(helper);
        var server = level.getServer();
        helper.assertTrue(Blocks.GLOWSTONE.defaultBlockState().is(AetherIITags.Blocks.AETHER_PORTAL_BLOCKS), "Рама портала");
        helper.assertTrue(AetherIIBlocks.POINTED_ICHORITE.defaultBlockState().is(AetherIITags.Blocks.ALKAHEST_RESISTANT),
                "Устойчивость к Alkahest из alpha.4.2");
        helper.assertTrue(AetherIIBlocks.SKYROOT_LEAF_PILE.asItem().components().has(DataComponents.COMPOSTABLE),
                "Компостирование листьев skyroot");
        var amber = AetherIIDataMaps.AMBER_HOURGLASS_FUELS.get(BuiltInRegistries.ITEM.wrapAsHolder(AetherIIItems.GOLDEN_AMBER));
        helper.assertTrue(amber != null && amber.powerTime() == 400, "Топливо песочных часов");
        helper.assertValueEqual(AetherIIDataMaps.BUCKET_REPLACEMENT.getAll(BuiltInRegistries.ITEM).size(), 8, "Замены вёдер");
        helper.assertValueEqual(AetherIIDataMaps.INFECTED_BLOCKS.getAll(BuiltInRegistries.BLOCK).size(), 4, "Заражение блоков");
        var colors = AetherIIDataMaps.AETHER_GRASS_COLORS.getAll(level.registryAccess().lookupOrThrow(Registries.BIOME));
        helper.assertValueEqual(colors.size(), 15, "Цвета травы с раскрытыми тегами биомов");
        helper.assertValueEqual(server.getAdvancements().getAllAdvancements().stream().filter(a -> aether(a.id())).count(),
                1362L, "Достижения");
        count(helper, server.reloadableRegistries().lookup(), Registries.LOOT_TABLE, 814);
        checkSlabDrops(helper, SlabType.BOTTOM, 1);
        checkSlabDrops(helper, SlabType.DOUBLE, 2);
        checkRecipes(helper);
    }

    private static void checkSlabDrops(GameTestHelper helper, SlabType type, int expected) {
        var slab = AetherIIBlocks.HOLYSTONE_SLAB;
        var state = slab.defaultBlockState().setValue(SlabBlock.TYPE, type);
        var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), null);
        int count = drops.stream().filter(s -> s.getItem() == slab.asItem()).mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(count, expected, "Добыча holystone_slab " + type);
    }

    private static void checkRecipes(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
        var priorities = ServerDataConverter.recipePriorities();
        var custom = new HashMap<String, Integer>();
        int total = 0;
        int prioritized = 0;
        for (var recipe : recipes) {
            var id = recipe.id().identifier();
            if (!aether(id)) continue;
            total++;
            if (priorities.getOrDefault(id.toString(), 0) > 0) {
                prioritized++;
                helper.assertValueEqual(prioritized, total, "Нарушен приоритет " + id);
            }
            var serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.value().getSerializer());
            if (aether(serializer)) custom.merge(serializer.getPath(), 1, Integer::sum);
        }
        helper.assertValueEqual(total, 1304, "Рецепты Aether II");
        // Четыре из 34 записей приоритета в архиве не имеют соответствующего рецепта.
        helper.assertValueEqual(prioritized, 30, "Приоритетные рецепты");
        helper.assertValueEqual(custom, Map.of(
                "hourglass_restoring", 109, "altar_enchanting", 89, "alkahest_purification", 26,
                "dust_irradiation", 18, "swet_gel_conversion", 6, "accessory_freezable", 3,
                "icestone_freezable", 3, "ambrosium_enchanting", 1, "alkahest_corrosion", 1, "loot_repair", 1
        ), "Рецепты специальных типов");
    }
}
