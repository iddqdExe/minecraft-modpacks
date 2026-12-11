package owmii.powah.lib.datamap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * Слияние файлов data_maps в формате NeoForge: values (id или #тег), replace, remove; файлы идут в порядке датапаков.
 */
class DataMapMergeTest {
    record Heat(int temperature) {
        static final Codec<Heat> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.INT.fieldOf("temperature").forGetter(Heat::temperature)).apply(b, Heat::new));
    }

    private static final Identifier MAGMA = Identifier.parse("minecraft:magma_block");
    private static final Identifier LAVA = Identifier.parse("minecraft:lava");
    private static final Identifier FLOWING_LAVA = Identifier.parse("minecraft:flowing_lava");
    private static final Identifier C_LAVA = Identifier.parse("c:lava");
    private static final Set<Identifier> KNOWN = Set.of(MAGMA, LAVA, FLOWING_LAVA);

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static Map<Identifier, Heat> resolve(DataMapMerge<Heat> merge) {
        return merge.resolve(tag -> tag.equals(C_LAVA) ? List.of(LAVA, FLOWING_LAVA) : List.of(), KNOWN::contains);
    }

    @Test
    void plainIdValues() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"minecraft:magma_block\": {\"temperature\": 800}}}"));

        assertEquals(Map.of(MAGMA, new Heat(800)), resolve(merge));
    }

    @Test
    void tagEntryExpandsToMembers() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"#c:lava\": {\"temperature\": 1000}}}"));

        assertEquals(Map.of(LAVA, new Heat(1000), FLOWING_LAVA, new Heat(1000)), resolve(merge));
    }

    @Test
    void laterFileOverridesEarlier() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"#c:lava\": {\"temperature\": 1000}}}"));
        merge.applyFile(json("{\"values\": {\"minecraft:lava\": {\"temperature\": 5}}}"));

        assertEquals(Map.of(LAVA, new Heat(5), FLOWING_LAVA, new Heat(1000)), resolve(merge));
    }

    @Test
    void replaceDropsEarlierFiles() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"minecraft:magma_block\": {\"temperature\": 800}}}"));
        merge.applyFile(json("{\"replace\": true, \"values\": {\"minecraft:lava\": {\"temperature\": 1}}}"));

        assertEquals(Map.of(LAVA, new Heat(1)), resolve(merge));
    }

    @Test
    void removeDeletesIdsAndTags() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"minecraft:magma_block\": {\"temperature\": 800}, \"#c:lava\": {\"temperature\": 1000}}}"));
        merge.applyFile(json("{\"remove\": [\"minecraft:magma_block\", \"#c:lava\"]}"));

        assertEquals(Map.of(), resolve(merge));
    }

    @Test
    void unknownIdsAreSkipped() {
        var merge = new DataMapMerge<>(Heat.CODEC);
        merge.applyFile(json("{\"values\": {\"othermod:hot_rock\": {\"temperature\": 9}, \"minecraft:magma_block\": {\"temperature\": 800}}}"));

        assertEquals(Map.of(MAGMA, new Heat(800)), resolve(merge));
    }

    @Test
    void invalidValueFailsTheFile() {
        var merge = new DataMapMerge<>(Heat.CODEC);

        assertThrows(IllegalArgumentException.class,
                () -> merge.applyFile(json("{\"values\": {\"minecraft:magma_block\": {\"temp\": 800}}}")));
    }
}
