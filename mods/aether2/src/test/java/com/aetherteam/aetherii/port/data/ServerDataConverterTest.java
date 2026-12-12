package com.aetherteam.aetherii.port.data;

import com.aetherteam.aetherii.port.pack.OriginalArchive;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class ServerDataConverterTest {
    private static final String BASE = "data/aether_ii/";

    @Test
    void spawnsKeepWeightsGroupSizeAndCosts() throws IOException {
        var biome = adapt("worldgen/biome", """
                {"attributes":{},"creature_spawn_probability":0.413,
                 "spawners":{"test:hostile":[{"type":"test:mob","minCount":2,"maxCount":7,"weight":9}],"ambient":[]},
                 "spawn_costs":{"test:mob":{"charge":0.3,"energy_budget":0.7}}}
                """);
        var attributes = biome.getAsJsonObject("attributes");
        assertEquals(0.413, attributes.get("minecraft:gameplay/creature_world_gen_spawn_probability").getAsDouble());
        var argument = attributes.getAsJsonObject("minecraft:gameplay/natural_mob_spawns").getAsJsonObject("argument");
        var groups = argument.getAsJsonObject("spawns_by_category");
        assertEquals(Set.of("test:hostile"), groups.keySet());
        var mob = groups.getAsJsonArray("test:hostile").get(0).getAsJsonObject();
        assertEquals(9, mob.get("weight").getAsInt());
        assertEquals(2, mob.getAsJsonObject("count").get("min_inclusive").getAsInt());
        assertEquals(7, mob.getAsJsonObject("count").get("max_inclusive").getAsInt());
        assertEquals(0.7, argument.getAsJsonObject("spawn_costs").getAsJsonObject("test:mob").get("energy_budget").getAsDouble());
        assertFalse(biome.has("spawners"));
    }

    @Test
    void nestedFeaturesAndProviderStatesAreConverted() throws IOException {
        var result = adapt("worldgen/configured_feature", """
                {"type":"test:outer","config":{"feature":{"type":"test:inner","config":{
                  "provider":{"type":"minecraft:simple_state_provider","state":{"Name":"test:log","Properties":{"axis":"z"}}},
                  "placement":[{"type":"minecraft:random_offset","xz_spread":4,"y_spread":-1}]}}}}
                """);
        var feature = result.getAsJsonObject("feature");
        assertEquals("z", feature.getAsJsonObject("provider").getAsJsonObject("properties").get("axis").getAsString());
        var offset = feature.getAsJsonArray("placement").get(0).getAsJsonObject();
        assertEquals("minecraft:offset", offset.get("type").getAsString());
        assertEquals(4, offset.get("x").getAsInt());
        assertEquals(4, offset.get("z").getAsInt());
        assertEquals(-1, offset.get("y").getAsInt());
    }

    @Test
    void preservesLootSequenceAndSurfaceConstant() throws IOException {
        var loot = adapt("loot_table", "{\"random_sequence\":\"test:cache\",\"pools\":[]}");
        var settings = adapt("worldgen/noise_settings", """
                {"noise":{},"noise_router":{"preliminary_surface_level":0},"surface_rule":{}}
                """);
        assertAll(() -> assertEquals(JsonParser.parseString("\"test:cache\""), loot.get("random_sequence")),
                () -> assertEquals(JsonParser.parseString("0"),
                        settings.getAsJsonObject("noise_router").get("chunk_surface_level")));
    }

    @Test
    void lootKeepsConditionalModifiersAndOrder() throws IOException {
        var table = adapt("loot_table", """
                {"pools":[{"functions":[{"function":"minecraft:set_count","count":2,"conditions":[
                {"condition":"minecraft:block_state_property","block":"test:slab","properties":{"type":"double"}},
                {"condition":"minecraft:survives_explosion"}]},{"function":"minecraft:explosion_decay"}]}]}
                """);
        var modifiers = table.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("modifier");
        var first = modifiers.get(0).getAsJsonObject();
        assertEquals(2, first.get("count").getAsInt());
        var when = first.getAsJsonObject("condition");
        assertEquals("minecraft:all_of", when.get("type").getAsString());
        var block = when.getAsJsonArray("terms").get(0).getAsJsonObject();
        assertEquals("minecraft:match_block", block.get("type").getAsString());
        assertEquals("test:slab", block.get("blocks").getAsString());
        assertEquals("double", block.getAsJsonObject("state").get("type").getAsString());
        assertEquals("minecraft:explosion_decay", modifiers.get(1).getAsJsonObject().get("type").getAsString());
    }

    @Test
    void recipeComponentsStaySpecificAndUnknownIngredientsFailWithPath() throws IOException {
        var recipe = adapt("recipe", """
                {"ingredient":{"neoforge:ingredient_type":"neoforge:components","items":"test:piece","components":{"test:hue":4}}}
                """);
        var item = recipe.getAsJsonObject("ingredient");
        assertEquals("fabric:components", item.get("fabric:type").getAsString());
        assertEquals("test:piece", item.get("base").getAsString());
        assertEquals(4, item.getAsJsonObject("components").get("test:hue").getAsInt());
        var failure = assertThrows(IOException.class, () -> adapt("recipe", """
                {"ingredient":{"neoforge:ingredient_type":"test:missing"}}
                """));
        assertTrue(failure.getMessage().contains("recipe/test.json"));
    }

    @Test
    void advancementConvertsNestedPlayerPredicatesAndRecipeConditions() throws IOException {
        var advancement = adapt("advancement", """
                {"criteria":{"craft":{"trigger":"minecraft:recipe_crafted","conditions":{"recipe_id":"test:recipe"}},
                "observe":{"trigger":"minecraft:location","conditions":{"player":[{"condition":"minecraft:entity_properties",
                "entity":"this","predicate":{"type_specific":{"type":"minecraft:player","looking_at":{"type":"test:entity"}}}}]}}}}
                """);
        var criteria = advancement.getAsJsonObject("criteria");
        assertEquals("test:recipe", criteria.getAsJsonObject("craft").getAsJsonObject("conditions").get("recipes").getAsString());
        var predicate = criteria.getAsJsonObject("observe").getAsJsonObject("conditions").getAsJsonObject("player")
                .getAsJsonObject("predicate").getAsJsonObject("minecraft:type_specific/player");
        assertEquals("test:entity", predicate.getAsJsonObject("looking_at").get("minecraft:entity_type").getAsString());
    }

    @Test
    void copiedBlockStateMigratesWithoutChangingStructurePalette() throws IOException {
        var state = new CompoundTag();
        state.putString("Name", "test:log");
        var axis = new CompoundTag();
        axis.putString("axis", "z");
        state.put("Properties", axis);
        var be = new CompoundTag();
        be.put("copy_state", state);
        var block = new CompoundTag();
        block.put("nbt", be);
        var blocks = new ListTag();
        blocks.add(block);
        var structure = new CompoundTag();
        structure.put("blocks", blocks);
        var palette = new ListTag();
        palette.add(state);
        structure.put("palette", palette);
        var out = new ByteArrayOutputStream();
        NbtIo.writeCompressed(structure, out);
        String path = BASE + "structure/test.nbt";
        var converted = ServerDataConverter.convert(Map.of(path, out.toByteArray()));
        var read = NbtIo.readCompressed(new ByteArrayInputStream(converted.get(path)), NbtAccounter.create(4096));
        assertEquals(palette, read.getListOrEmpty("palette"));
        var copy = read.getListOrEmpty("blocks").getCompoundOrEmpty(0).getCompoundOrEmpty("nbt").getCompoundOrEmpty("copy_state");
        assertEquals("test:log", copy.getStringOr("id", ""));
        assertEquals(axis, copy.getCompoundOrEmpty("properties"));
    }

    @Test
    void aqueductTypoIsFixedOnlyOnTemplateLocations() throws IOException {
        var pool = adapt("worldgen/template_pool", """
                {"elements":[{"element":{"location":"aether_ii:veradexain_aqueduct/small_aqueduct_01"}},
                             {"element":{"location":"test:veradexain_aqueduct/small_aqueduct_01"}}]}
                """).getAsJsonArray("elements");
        assertEquals("aether_ii:veradexian_aqueduct/small_aqueduct_01",
                pool.get(0).getAsJsonObject().getAsJsonObject("element").get("location").getAsString());
        assertEquals("test:veradexain_aqueduct/small_aqueduct_01",
                pool.get(1).getAsJsonObject().getAsJsonObject("element").get("location").getAsString());
    }

    @Test
    void arilumLanternTagsOnlyReplaceTheExactPinkWoolEntry() throws IOException {
        String item = BASE + "tags/item/arilum_lantern.json";
        String block = BASE + "tags/block/arilum_lantern.json";
        String other = BASE + "tags/item/cloudwool.json";
        String wrongNamespace = "data/other/tags/item/arilum_lantern.json";
        String synthetic = """
                {"replace":false,"values":["other:pink_cloudwool","aether_ii:pink_cloudwool",
                  "#aether_ii:pink_cloudwool","aether_ii:pink_cloudwool_extra"]}
                """;
        byte[] source = synthetic.getBytes(UTF_8);
        var result = ServerDataConverter.convert(Map.of(item, source, block, source, other, source, wrongNamespace, source));
        var expected = JsonParser.parseString(synthetic.replace("\"aether_ii:pink_cloudwool\"", "\"aether_ii:pink_arilum_lantern\""));
        assertEquals(expected, parse(result.get(item)));
        assertEquals(expected, parse(result.get(block)));
        assertArrayEquals(source, result.get(other));
        assertArrayEquals(source, result.get(wrongNamespace));
        var second = ServerDataConverter.convert(result);
        assertArrayEquals(result.get(item), second.get(item));
        assertArrayEquals(result.get(block), second.get(block));
    }

    @Test
    @EnabledIfSystemProperty(named = "aether.original", matches = ".+")
    void officialArchiveConvertsDeterministically() throws IOException {
        var input = OriginalArchive.readData(Path.of(System.getProperty("aether.original")));
        assertEquals(5200, input.size());
        var result = ServerDataConverter.convert(input);
        assertEquals(5200, result.size());
        assertEquals(34, ServerDataConverter.recipePriorities().size());
        for (String kind : Set.of("item", "block")) {
            var lanterns = parse(result.get(BASE + "tags/" + kind + "/arilum_lantern.json")).getAsJsonArray("values");
            assertEquals(16, lanterns.size());
            assertEquals(16, lanterns.asList().stream().distinct().count());
            assertTrue(lanterns.asList().stream().allMatch(id -> id.getAsString().endsWith("_arilum_lantern")));
        }
        assertEquals(206, count(result, "worldgen/feature/"));
        assertEquals(152, count(result, "worldgen/placed_feature/"));
        assertEquals(16, count(result, "worldgen/biome/"));
        assertEquals(298, count(result, "structure/"));
        assertTemplateReferences(result);
        assertEquals(1362, count(result, "advancement/"));
        assertEquals(1304, count(result, "recipe/"));
        assertEquals(814, count(result, "loot_table/"));
        assertEquals(47, result.entrySet().stream().filter(e -> e.getKey().endsWith(".nbt")
                && !Arrays.equals(input.get(e.getKey()), e.getValue())).count());
        var types = result.entrySet().stream().filter(e -> e.getKey().startsWith(BASE + "recipe/"))
                .map(e -> parse(e.getValue()).get("type").getAsString()).filter(t -> t.startsWith("aether_ii:"))
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        assertEquals(10, types.size());
        assertEquals(257L, types.values().stream().mapToLong(Long::longValue).sum());
        var second = ServerDataConverter.convert(input);
        assertEquals(result.keySet(), second.keySet());
        result.forEach((name, contents) -> {
            assertFalse(name.startsWith("data/neoforge/") || name.contains("/configured_feature/"), name);
            assertArrayEquals(contents, second.get(name), name);
            if (name.endsWith(".json")) {
                assertFalse(new String(contents, UTF_8).contains("neoforge:"), name);
                assertNotNull(parse(contents), name);
            }
        });
    }

    private static void assertTemplateReferences(Map<String, byte[]> converted) {
        // В alpha.4.2 вертикальных вариантов нет. Их нельзя заменять горизонтальными без проверки стыков.
        Set<String> missing = new HashSet<>();
        for (char from = 'a'; from <= 'e'; from++) {
            for (char to = from; to <= 'e'; to++) {
                missing.add("aether_ii:infected_guardian_tree/corridors/" + from + "-" + to + "_v_01");
            }
        }
        int references = 0;
        for (var entry : converted.entrySet()) {
            if (!entry.getKey().startsWith(BASE + "worldgen/template_pool/")) continue;
            for (var item : parse(entry.getValue()).getAsJsonArray("elements")) {
                var location = item.getAsJsonObject().getAsJsonObject("element").get("location");
                if (location == null) continue;
                references++;
                String id = location.getAsString();
                String path = "data/" + id.replace(":", "/structure/") + ".nbt";
                assertTrue(converted.containsKey(path) || missing.remove(id), entry.getKey() + " → " + id);
            }
        }
        assertEquals(293, references);
        assertEquals(Set.of(), missing);
    }

    private static long count(Map<String, byte[]> converted, String path) {
        return converted.keySet().stream().filter(key -> key.startsWith(BASE + path)).count();
    }

    private static JsonObject adapt(String path, String input) throws IOException {
        var data = ServerDataConverter.convert(Map.of(BASE + path + "/test.json", input.getBytes(UTF_8)));
        String key = BASE + path.replace("configured_feature", "feature") + "/test.json";
        return parse(data.get(key));
    }

    private static JsonObject parse(byte[] value) {
        return JsonParser.parseString(new String(value, UTF_8)).getAsJsonObject();
    }
}
