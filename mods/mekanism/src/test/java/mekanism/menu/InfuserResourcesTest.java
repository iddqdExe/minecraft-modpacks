package mekanism.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Проверка ссылок без загрузки клиентского рендера. Вид модели в мире проверяется отдельно на стенде. */
class InfuserResourcesTest {
    private static final String ASSETS = "/assets/mekanism/";

    private static JsonObject json(String path) throws IOException {
        try (var stream = InfuserResourcesTest.class.getResourceAsStream(ASSETS + path + ".json")) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void allFacingsAndItemUseTheSameTexturedModel() throws IOException {
        String model = "mekanism:block/metallurgic_infuser";
        var variants = json("blockstates/metallurgic_infuser").getAsJsonObject("variants");
        int rotation = 0;
        for (String face : List.of("north", "east", "south", "west")) {
            var variant = variants.getAsJsonObject("facing=" + face);
            assertEquals(model, variant.get("model").getAsString());
            assertEquals(rotation, variant.has("y") ? Math.floorMod(variant.get("y").getAsInt(), 360) : 0);
            rotation += 90;
        }
        var item = json("items/metallurgic_infuser").getAsJsonObject("model");
        assertEquals("minecraft:model", item.get("type").getAsString());
        assertEquals(model, item.get("model").getAsString());

        var block = json("models/block/metallurgic_infuser");
        assertEquals(10, block.getAsJsonArray("elements").size());
        for (var entry : block.getAsJsonObject("textures").entrySet()) {
            String texture = entry.getValue().getAsString();
            assertTrue(texture.startsWith("mekanism:"), texture);
            String path = ASSETS + "textures/" + texture.substring("mekanism:".length()) + ".png";
            assertNotNull(getClass().getResource(path), path);
        }
    }

    @Test
    void infuserControlsAndIngredientsAreTranslatedInBothLanguages() throws IOException {
        var english = json("lang/en_us");
        var russian = json("lang/ru_ru");
        // Те же 133 предмета, химиката и тега. Вместо 33 подписей прежнего экрана
        // проверяем 33 настоящие подписи управления, предупреждений и состояния.
        try (var stream = getClass().getResourceAsStream("/infuser-languages.txt")) {
            assertNotNull(stream);
            var keys = new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            assertEquals(166, keys.size());
            assertEquals(166, keys.stream().distinct().count());
            for (String key : keys) {
                for (var language : List.of(english, russian)) {
                    assertTrue(language.has(key), key);
                    assertTrue(!language.get(key).getAsString().isBlank(), key);
                }
            }
        }
        for (String key : List.of("block.mekanism.metallurgic_infuser", "chemical.mekanism.redstone",
                "item.mekanism.ingot_osmium", "item.mekanism.basic_control_circuit", "item.mekanism.alloy_infused",
                "button.mekanism.config", "chemical_mode.mekanism.dumping")) {
            assertTrue(english.has(key), key);
            assertTrue(russian.has(key), key);
        }
    }
}
