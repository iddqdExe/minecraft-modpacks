package io.github.iddqdexe.sbscore;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.impl.resource.pack.ModResourcePackCreator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.resources.sounds.SoundEventRegistrationSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.OverlayMetadataSection;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TrueEndingTest {
	private static final String MOD = "mr_true_ending";

	@BeforeAll
	static void init() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void originalMetadataFailsOnlyOnClient() throws IOException {
		var mod = FabricLoader.getInstance().getModContainer(MOD).orElseThrow();
		assertEquals("1-v1.1.4d", mod.getMetadata().getVersion().getFriendlyString());
		try (var stream = Files.newInputStream(mod.findPath("pack.mcmeta").orElseThrow())) {
			var raw = ResourceMetadata.fromJsonStream(stream);
			var pack = assertThrows(JsonParseException.class, () -> raw.getSection(PackMetadataSection.CLIENT_TYPE));
			assertTrue(pack.getMessage().contains("supported_formats"));
			var overlays = assertThrows(JsonParseException.class, () -> raw.getSection(OverlayMetadataSection.CLIENT_TYPE));
			assertTrue(overlays.getMessage().contains("Overlay \"1.21.5\" key formats"));
			assertTrue(raw.getSection(PackMetadataSection.SERVER_TYPE).isPresent());
			var version = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
			assertEquals(List.of("1.21.5", "1.21.9", "26.3"),
					raw.getSection(OverlayMetadataSection.SERVER_TYPE).orElseThrow().overlaysForVersion(version));
		}
	}

	@Test
	void fabricPreservesDataOverlays() throws IOException {
		var data = loadPack(PackType.SERVER_DATA);
		try (var metadata = data.openMetadata()) {
			var version = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
			var overlays = metadata.getMetadataSection(OverlayMetadataSection.SERVER_TYPE);
			assertEquals(List.of("1.21.5", "1.21.9", "26.3"), overlays.overlaysForVersion(version));
		}
	}

	private static Pack loadPack(PackType type) {
		var packs = new ArrayList<Pack>();
		new ModResourcePackCreator(type).loadPacks(packs::add);
		var pack = packs.stream().filter(p -> MOD.equals(p.getId())).findFirst().orElseThrow();
		assertTrue(pack.getCompatibility().isCompatible());
		return pack;
	}

	@Test
	void fabricLoadsSoundsFromOriginalJar() throws IOException {
		var pack = loadPack(PackType.CLIENT_RESOURCES);
		try (var metadata = pack.openMetadata()) {
			assertNotNull(metadata.getMetadataSection(PackMetadataSection.CLIENT_TYPE));
			assertNotNull(metadata.getMetadataSection(OverlayMetadataSection.CLIENT_TYPE));
		}
		try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, pack.open().toList());
				var reader = resources.openAsReader(Identifier.parse("true_ending:sounds.json"))) {
			var events = JsonParser.parseReader(reader).getAsJsonObject();
			var expected = Map.of("music.dragon", "dragon", "music.dragon_defeat", "free_the_end", "music.sily", "dragon");
			assertEquals(expected.keySet(), events.keySet());
			for (var entry : expected.entrySet()) {
				var event = new SoundEventRegistrationSerializer().deserialize(events.get(entry.getKey()), null, null);
				var path = event.getSounds().getFirst().getPath();
				assertEquals(Identifier.parse("true_ending:sounds/" + entry.getValue() + ".ogg"), path);
				try (var sound = resources.open(path)) {
					assertArrayEquals(new byte[] {'O', 'g', 'g', 'S'}, sound.readNBytes(4));
				}
			}
		}
	}
}
