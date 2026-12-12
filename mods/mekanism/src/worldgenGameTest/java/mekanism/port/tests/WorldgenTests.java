package mekanism.port.tests;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import mekanism.common.Mekanism;
import mekanism.common.tags.MekanismTags;
import mekanism.common.world.ResizableDiskFeature;
import mekanism.common.world.ResizableOreFeature;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;

public class WorldgenTests {
    private static final Map<String, Integer> TOP = Map.of("osmium", 319, "tin", 94, "lead", 64, "uranium", 8, "fluorite", 23);

    private static Set<Identifier> modifiers(GameTestHelper test) throws Exception {
        Set<Identifier> ids = new HashSet<>();
        for (String file : Set.of("osmium", "tin", "lead", "uranium", "fluorite", "salt")) {
            String path = "/data/mekanism/neoforge/biome_modifier/" + file + ".json";
            try (var reader = new InputStreamReader(Mekanism.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                test.assertValueEqual("#mekanism:spawn_ores", json.get("biomes").getAsString(), path);
                test.assertValueEqual("underground_ores", json.get("step").getAsString(), path);
                var names = json.get("features");
                if (names.isJsonArray()) names.getAsJsonArray().forEach(name -> ids.add(Identifier.parse(name.getAsString())));
                else ids.add(Identifier.parse(names.getAsString()));
            }
        }
        test.assertValueEqual(11, ids.size(), "Число исходных размещений");
        return ids;
    }

    @GameTest(maxTicks = 400)
    public void normalOrePlacement(GameTestHelper test) throws Exception {
        var level = test.getLevel();
        test.assertValueEqual(0L, level.getSeed(), "Зерно мира");
        var expected = modifiers(test);
        int selected = 0;
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        for (var entry : biomes.listElements().toList()) {
            var features = entry.value().getGenerationSettings().features();
            boolean eligible = entry.is(MekanismTags.Biomes.SPAWN_ORES);
            if (eligible) selected++;
            Set<Identifier> actual = new HashSet<>();
            for (int step = 0; step < features.size(); step++) {
                for (var feature : features.get(step)) {
                    var id = feature.unwrapKey().orElseThrow().identifier();
                    if (!id.getNamespace().equals("mekanism")) continue;
                    test.assertTrue(eligible && step == GenerationStep.Decoration.UNDERGROUND_ORES.ordinal(), "Лишняя фича " + id);
                    test.assertTrue(actual.add(id), "Повторная фича " + id);
                    var value = feature.value().feature().value();
                    test.assertTrue(id.getPath().equals("salt") ? value instanceof ResizableDiskFeature : value instanceof ResizableOreFeature,
                            "Неверный тип фичи " + id);
                }
            }
            if (eligible) test.assertValueEqual(expected, actual, "Размещения в " + entry.key());
        }
        test.assertTrue(selected > 0 && selected < biomes.size(), "Тег spawn_ores потерял область действия");
        Map<Block, String> blocks = new HashMap<>();
        for (var name : TOP.keySet()) {
            for (String prefix : Set.of("", "deepslate_")) {
                var id = prefix + name + "_ore";
                blocks.put(BuiltInRegistries.BLOCK.getOptional(Mekanism.rl(id)).orElseThrow(), id);
            }
        }
        blocks.put(BuiltInRegistries.BLOCK.getOptional(Mekanism.rl("block_salt")).orElseThrow(), "block_salt");
        Map<String, IntSummaryStatistics> found = new TreeMap<>();
        // Побережье (соль) и гора с верхней жилой осмия на том же зерне. Индексы даны в чанках.
        sample(level, blocks, found, 0, 0, 8);
        sample(level, blocks, found, -65, 87, 3);
        test.assertTrue(found.containsKey("osmium_ore") && found.get("osmium_ore").getMax() > 80, "Нет верхней жилы осмия");
        System.out.println("Mekanism ore sample seed=0 biomes=" + selected + " " + found);
        for (var entry : found.entrySet()) {
            var name = entry.getKey();
            var stats = entry.getValue();
            String type = name.replace("deepslate_", "").replace("_ore", "");
            // Проверяем диапазон с запасом на радиус крайних блоков жилы.
            int min = type.equals("tin") ? -36 : level.getMinY();
            int max = type.equals("block_salt") ? level.getSeaLevel() + 2 : TOP.get(type) + 4;
            test.assertTrue(stats.getMin() >= min && stats.getMax() <= max, "Высота " + entry);
        }
        test.assertTrue(found.keySet().containsAll(blocks.values()), "Образец не содержит все варианты руд " + found.keySet());
        test.succeed();
    }

    private static void sample(net.minecraft.server.level.ServerLevel level, Map<Block, String> blocks,
            Map<String, IntSummaryStatistics> found, int startX, int startZ, int width) {
        for (int x = startX; x < startX + width; x++) {
            for (int z = startZ; z < startZ + width; z++) {
                level.getChunk(x, z).findBlocks(state -> blocks.containsKey(state.getBlock()), (pos, state) ->
                        found.computeIfAbsent(blocks.get(state.getBlock()), k -> new IntSummaryStatistics()).accept(pos.getY()));
            }
        }
    }
}
