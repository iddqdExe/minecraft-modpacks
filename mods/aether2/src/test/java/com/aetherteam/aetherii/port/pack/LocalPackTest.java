package com.aetherteam.aetherii.port.pack;

import com.aetherteam.aetherii.port.assets.ClientAssetConverter;
import com.aetherteam.aetherii.port.data.ServerDataConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class LocalPackTest {
    @TempDir Path temp;

    @Test
    void rejectsMissingTruncatedAndTamperedArchives() throws IOException {
        var file = temp.resolve("original.jar");
        assertTrue(assertThrows(IOException.class, () -> OriginalArchive.readData(file))
                .getMessage().contains(OriginalArchive.VERSION_URL));
        Files.writeString(file, "bad zip");
        assertThrows(IOException.class, () -> OriginalArchive.readAssets(file));
        try (RandomAccessFile wrong = new RandomAccessFile(file.toFile(), "rw")) {
            wrong.setLength(81_041_337);
        }
        assertTrue(assertThrows(IOException.class, () -> OriginalArchive.readData(file))
                .getMessage().contains("SHA-512"));
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (var entry : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    @Test
    void nestedLibraryContributesOnlyItsOwnResources() throws IOException {
        byte[] content = {42};
        byte[] nitrogen = zip(Map.of("assets/nitrogen_internals/test", content,
                "assets/minecraft/other", content, "META-INF/MANIFEST.MF", content));
        byte[] outer = zip(Map.of("data/aether_ii/value", content, "assets/aether_ii/one", content,
                "assets/aether_ii/Foo.class", content, "com/Example.class", content,
                "META-INF/jarjar/nitrogen_internals-26.1.2-1.3.5-neoforge.jar", nitrogen));
        var server = OriginalArchive.read(new ByteArrayInputStream(outer), false);
        assertEquals(1, server.size());
        assertArrayEquals(content, server.get("data/aether_ii/value"));
        var client = OriginalArchive.read(new ByteArrayInputStream(outer), true);
        assertEquals(2, client.size());
        assertArrayEquals(content, client.get("assets/nitrogen_internals/test"));
        assertArrayEquals(content, client.get("assets/aether_ii/one"));
        assertThrows(IOException.class, () -> OriginalArchive.read(new ByteArrayInputStream(nitrogen), true));
    }

    @Test
    void honorsDirectoryBoundariesAndResourceSides() {
        var data = PackType.SERVER_DATA;
        var pack = LocalPack.fromFiles(null, data, Map.of(
                "data/example/oak/a", new byte[]{1}, "data/example/oak/b/c", new byte[]{2},
                "data/example/oak_extra/c", new byte[]{3}));
        var seen = new java.util.HashSet<Identifier>();
        pack.listResources(data, "example", "oak", (name, stream) -> seen.add(name));
        assertEquals(2, seen.size());
        assertNull(pack.getResource(PackType.CLIENT_RESOURCES, Identifier.parse("example:oak/a")));
        assertNull(pack.getResource(data, Identifier.parse("other:oak/a")));
        assertThrows(IllegalArgumentException.class, () ->
                LocalPack.fromFiles(null, data, Map.of("assets/example/path", new byte[0])));
    }

    @Test
    @EnabledIfSystemProperty(named = "aether.original", matches = ".+")
    void listsAndReadsEveryConvertedResource() throws IOException {
        var file = Path.of(System.getProperty("aether.original"));
        checkPack(PackType.SERVER_DATA, ServerDataConverter.convert(OriginalArchive.readData(file)));
        checkPack(PackType.CLIENT_RESOURCES, ClientAssetConverter.convert(OriginalArchive.readAssets(file)));
    }

    private static void checkPack(PackType type, Map<String, byte[]> files) throws IOException {
        var pack = LocalPack.fromFiles(null, type, files);
        Map<Identifier, byte[]> byId = new HashMap<>();
        for (String namespace : pack.getNamespaces(type)) {
            pack.listResources(type, namespace, "", (id, stream) -> {
                try (var input = stream.get()) {
                    assertNull(byId.put(id, input.readAllBytes()));
                } catch (IOException e) {
                    fail(id.toString(), e);
                }
            });
        }
        assertEquals(files.size(), byId.size());
        for (var entry : byId.entrySet()) {
            var id = entry.getKey();
            byte[] expected = files.get(type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath());
            assertArrayEquals(expected, entry.getValue(), id.toString());
            try (var stream = pack.getResource(type, id).get()) {
                assertArrayEquals(expected, stream.readAllBytes(), id.toString());
            }
        }
        pack.close();
    }
}
