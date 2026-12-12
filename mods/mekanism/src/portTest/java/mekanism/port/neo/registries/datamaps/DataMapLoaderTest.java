package mekanism.port.neo.registries.datamaps;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mekanism.TestBootstrap;
import mekanism.api.datamaps.holderset.DataMapHolderSetMerger;
import mekanism.api.datamaps.holderset.DataMapHolderSetRemover;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.codec.HolderSetCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.tags.TagKey;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DataMapLoaderTest {
    private static final ResourceKey<Registry<String>> KEY = ResourceKey.createRegistryKey(Identifier.parse("test:kind"));
    private static final Identifier ID = Identifier.parse("mekanism:attributes");
    private static final ResourceKey<String> A = ResourceKey.create(KEY, Identifier.parse("test:a"));
    private static final ResourceKey<String> B = ResourceKey.create(KEY, Identifier.parse("test:b"));
    private static final TagKey<String> ALL = TagKey.create(KEY, Identifier.parse("test:all"));
    private static final DataMapType<String, Integer> NUMBERS = DataMapType.builder(ID, KEY, Codec.INT).build();

    @TempDir Path temp;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    private static Registry<String> registry() {
        var registry = new MappedRegistry<>(KEY, Lifecycle.stable());
        Registry.register(registry, A, "a");
        Registry.register(registry, B, "b");
        registry.bindTags(Map.of(ALL, List.of(registry.getOrThrow(A), registry.getOrThrow(B))));
        return registry.freeze();
    }

    private <T> DataMapLoader.Table<String, T> read(Registry<String> registry, DataMapType<String, T> type,
            String... layers) throws IOException {
        var resources = new FallbackResourceManager(PackType.SERVER_DATA, "mekanism");
        for (int i = 0; i < layers.length; i++) {
            String name = "layer-" + i;
            Path root = temp.resolve(name);
            Path file = root.resolve("data/mekanism/data_maps/test/kind/attributes.json");
            Files.createDirectories(file.getParent());
            Files.writeString(file, layers[i]);
            var location = new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty());
            resources.push(new PathPackResources(location, root));
        }
        return DataMaps.read(type, new RegistryAccess.ImmutableRegistryAccess(List.of(registry)), resources);
    }

    @Test
    void higherPackWinsAndRemoveRunsAfterTagExpansion() throws IOException {
        var registry = registry();
        var result = read(registry, NUMBERS, """
                {"values":{"test:a": 1, "test:b": 2}}
                """, """
                {"values":{"#test:all": 3}, "remove":["test:b"]}
                """);
        assertEquals(Map.of(A, 3), result.values());
        assertEquals(3, result.get(registry.getOrThrow(A)));
        assertNull(result.get(registry().getOrThrow(A)));
        assertNull(result.get(Holder.direct("a")));
        assertThrows(UnsupportedOperationException.class, () -> result.values().clear());
    }

    @Test
    void unknownKeysDoNotDiscardValidEntriesInSameLayer() throws IOException {
        var result = read(registry(), NUMBERS, """
                {"values":{"test:unknown": 42, "test:b": 5}, "remove":["test:absent"]}
                """);
        assertEquals(Map.of(B, 5), result.values());
    }

    @Test
    void replacementClearsEarlierLayers() throws IOException {
        var registry = registry();
        var result = read(registry, NUMBERS, """
                {"values":{"#test:all": 1}}
                """, """
                {"replace":true, "values":{"test:b": 5}}
                """);
        assertEquals(Map.of(B, 5), result.values());
        assertEquals(5, result.get(registry.getOrThrow(B)));
    }

    @Test
    void skipsWholeInvalidLayersEvenAfterReplaceAndPartialWrites() throws IOException {
        var result = read(registry(), NUMBERS, """
                {"values":{"test:a": 1}}
                """, """
                {"replace":true, "values":{"test:a": 7, "test:b":"bad"}}
                """, "{", """
                {"values":{"test:b": 5}}
                """);
        assertEquals(Map.of(A, 1, B, 5), result.values());
    }

    @Test
    void invalidSchemaNeverClearsLowerPack() throws IOException {
        for (String invalid : List.of("""
                {"replace":true, "valuse":{}}
                """, """
                {"remove":["test:a"]}
                """, """
                {"replace":true, "values":[]}
                """, """
                {"replace":"true", "values":{}}
                """, """
                {"replace":true, "values":{}, "remove":[false]}
                """)) {
            var result = read(registry(), NUMBERS, """
                    {"values":{"test:a": 1}}
                    """, invalid, """
                    {"values":{"test:b":{"value":5}}}
                    """);
            assertEquals(Map.of(A, 1, B, 5), result.values(), invalid);
        }
    }

    @Test
    void holderSetsUseOriginalMekanismMergerAndRemover() throws IOException {
        var registry = registry();
        Codec<Holder<String>> holder = registry.holderByNameCodec();
        Codec<HolderSet<String>> items = HolderSetCodec.create(KEY, holder, false);
        var type = AdvancedDataMapType.builder(ID, KEY, items)
                .synced(items, true)
                .merger(DataMapHolderSetMerger.instance())
                .remover(DataMapHolderSetRemover.<String, String>codec(KEY, holder))
                .build();
        assertSame(items, type.networkCodec());
        assertTrue(type.mandatorySync());
        String base = """
                {"values":{"#test:all": "test:a"}}
                """;
        String extra = """
                {"values":{"test:a":"test:b", "test:b":{"replace":true, "value":"test:b"}}}
                """;
        var combined = read(registry, type, base, extra);
        assertEquals(2, combined.values().get(A).size());
        assertEquals(1, combined.values().get(B).size());
        var trimmed = read(registry, type, base, extra, """
                {"values":{}, "remove":{"#test:all":"test:b"}}
                """);
        assertTrue(trimmed.values().get(A).contains(registry.getOrThrow(A)));
        assertFalse(trimmed.values().get(A).contains(registry.getOrThrow(B)));
        assertFalse(trimmed.values().containsKey(B));
        var listed = read(registry, type, base, extra, """
                {"values":{}, "remove":[{"key":"test:a", "remover":"test:b"}, "test:b"]}
                """);
        assertEquals(trimmed.values(), listed.values());
    }
}
