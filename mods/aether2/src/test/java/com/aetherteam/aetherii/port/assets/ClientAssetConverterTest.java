package com.aetherteam.aetherii.port.assets;

import com.aetherteam.aetherii.port.pack.OriginalArchive;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.ROOT;
import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.TEXTURES;
import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.convert;
import static org.junit.jupiter.api.Assertions.*;

class ClientAssetConverterTest {
    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject json(Map<String, byte[]> files, String path) {
        return JsonParser.parseString(new String(files.get(ROOT + path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void changesLoadersAndMovesLightEmissionOffSprite() throws IOException {
        var input = Map.of(
                ROOT + "models/block/leaves.json", utf8("""
                    {"loader":"neoforge:composite","children":{"base":"test:original"}}
                    """),
                ROOT + "models/item/sample.json", utf8("""
                    {"textures":{"layer0":"test:base","layer1":{"neoforge_data":{"light_emission":6},"sprite":"test:lit"}}}
                    """),
                ROOT + "blockstates/sample_trunk.json", utf8("""
                    {"multipart":[{"apply":{"type":"aether_ii:trunk_corners","corner":"test:tip"}}]}
                    """));
        var result = convert(input);
        var leaves = json(result, "models/block/leaves.json");
        assertEquals("aether_ii:composite", leaves.get("fabric:type").getAsString());
        assertFalse(leaves.has("loader"));
        assertEquals("test:original", leaves.getAsJsonObject("children").get("base").getAsString());
        var item = json(result, "models/item/sample.json");
        assertEquals("aether_ii:face_data", item.get("fabric:type").getAsString());
        assertEquals(6, item.getAsJsonObject("face_data").getAsJsonObject("layer1").get("light_emission").getAsInt());
        assertEquals("test:lit", item.getAsJsonObject("textures").get("layer1").getAsString());
        var trunk = json(result, "blockstates/sample_trunk.json").getAsJsonArray("multipart").get(0)
                .getAsJsonObject().getAsJsonObject("apply");
        assertEquals("aether_ii:trunk_corners", trunk.get("fabric:type").getAsString());
        assertFalse(trunk.has("type"));
        assertTrue(json(input, "models/block/leaves.json").has("loader"));
    }

    @Test
    void keepsCustomSoundsAndMovesPaletteOnlyOnce() throws IOException {
        String palette = "item/color_palettes/from.png";
        byte[] binary = {1, 2, 3};
        var output = convert(Map.of(
                TEXTURES + palette, binary,
                ROOT + "sounds.json", utf8("""
                    {"test":{"sounds":["block/demo",{"name":"item/echo","pitch":0.4},"test:sound"]}}
                    """)));
        var sounds = json(output, "sounds.json").getAsJsonObject("test").getAsJsonArray("sounds");
        assertEquals("minecraft:block/demo", sounds.get(0).getAsString());
        assertEquals("minecraft:item/echo", sounds.get(1).getAsJsonObject().get("name").getAsString());
        assertEquals(0.4, sounds.get(1).getAsJsonObject().get("pitch").getAsDouble());
        assertEquals("test:sound", sounds.get(2).getAsString());
        assertFalse(output.containsKey(TEXTURES + palette));
        assertSame(binary, output.get(TEXTURES + "palettes/" + palette));
    }

    @Test
    void movesSignFacesAndPreservesRotations() throws IOException {
        BufferedImage source = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 32; y++) source.setRGB(x, y, 0xff000000 | x << 8 | y);
        }
        var png = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(png)) {
            ImageIO.write(source, "png", stream);
        }
        var output = convert(Map.of(
                ROOT + "models/block/test_hanging_sign.json", utf8("""
                    {"textures":{"particle":"test:bark"}}
                    """),
                TEXTURES + "entity/signs/hanging/test.png", png.toByteArray()));
        var variants = json(output, "blockstates/test_hanging_sign.json").getAsJsonObject("variants");
        assertEquals(32, variants.size());
        var attached = variants.getAsJsonObject("attached=true,rotation=14");
        assertEquals("aether_ii:block/test_hanging_sign_attached_rot_2", attached.get("model").getAsString());
        assertEquals(270, attached.get("y").getAsInt());
        var wall = json(output, "blockstates/test_wall_hanging_sign.json").getAsJsonObject("variants");
        assertEquals(4, wall.size());
        assertEquals(90, wall.getAsJsonObject("facing=west").get("y").getAsInt());
        var attachedModel = json(output, "models/block/test_hanging_sign_attached_rot_2.json");
        assertEquals("minecraft:block/template_attached_hanging_sign_rot_2", attachedModel.get("parent").getAsString());
        assertEquals("test:bark", attachedModel.getAsJsonObject("textures").get("particle").getAsString());
        BufferedImage tile = ImageIO.read(new ByteArrayInputStream(output.get(TEXTURES + "block/test_hanging_sign.png")));
        assertEquals(32, tile.getWidth());
        assertEquals(32, tile.getHeight());
        assertEquals(source.getRGB(35, 3), tile.getRGB(0, 9));
        assertEquals(source.getRGB(14, 6), tile.getRGB(20, 0));
        assertEquals(source.getRGB(10, 14), tile.getRGB(10, 16));
        assertEquals(0, tile.getRGB(0, 31));
    }

    @Test
    void rejectsUnknownShaderInterfacesWithTheirPath() {
        String path = ROOT + "shaders/core/cloud_cover.fsh";
        IOException cause = assertThrows(IOException.class, () -> convert(Map.of(path,
                utf8("#version 150\nin float unbound;\n"))));
        assertTrue(cause.getMessage().contains(path));
    }

    @Test
    @EnabledIfSystemProperty(named = "aether.original", matches = ".+")
    void convertsFullArchiveDeterministically() throws IOException {
        var original = OriginalArchive.readAssets(Path.of(System.getProperty("aether.original")));
        assertEquals(5845, original.size());
        var first = convert(original);
        var second = convert(original);
        assertEquals(5903, first.size());
        assertEquals(first.keySet(), second.keySet());
        first.forEach((key, bytes) -> assertArrayEquals(bytes, second.get(key), key));
        assertEquals(49, first.keySet().stream().filter(k -> k.startsWith(TEXTURES + "palettes/")).count());
        assertEquals(18, first.keySet().stream().filter(k -> k.startsWith("assets/nitrogen_internals/")).count());
        assertEquals(32, first.keySet().stream().filter(k -> k.startsWith(ROOT + "neoforge/animations/")).count());
        for (String id : new String[]{"cloud_cover", "entity_dither"}) {
            String shader = new String(first.get(ROOT + "shaders/core/" + id + ".fsh"), StandardCharsets.UTF_8);
            assertTrue(shader.startsWith("#version 330"));
            assertFalse(shader.contains("#moj_import"));
            assertTrue(shader.contains("OIT_ALPHA_ONLY"));
            assertTrue(shader.contains("OIT_ACCUMULATE"));
            assertTrue(shader.contains("layout(location = 0)"));
        }
    }
}
