package com.aetherteam.nitrogen.world.biomemodifier;

import com.google.gson.JsonElement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BiomeModifierManagerTest {
    @TempDir Path pack;

    @Test
    void leavesNeoForgeFeatureRegistrationToFabricPorts() throws IOException {
        for (String mod : List.of("primity", "powah", "oritech")) {
            write(mod + "/neoforge/biome_modifier/ore", "neoforge:add_features");
        }
        write("addon/neoforge/biome_modifier/spawn", "nitrogen_internals:add_mob_charge");
        assertEquals(Set.of(Identifier.parse("addon:spawn")), prepare().keySet());
    }

    @Test
    void registeredLegacySerializerAndMalformedTypesReachDecoder() throws IOException {
        write("addon/neoforge/biome_modifier/custom", "neoforge:custom");
        write("addon/neoforge/biome_modifier/invalid", "neoforge:bad id");
        Files.writeString(pack.resolve("data/addon/neoforge/biome_modifier/missing.json"), "{}");
        assertEquals(Set.of(Identifier.parse("addon:custom"), Identifier.parse("addon:invalid"),
                Identifier.parse("addon:missing")), prepare().keySet());
    }

    @Test
    void ownErrorsStillReachDecoderAndPrimaryPathWins() throws IOException {
        write("addon/neoforge/biome_modifier/bad", "nitrogen_internals:misspelled");
        write("addon/neoforge/biome_modifier/test", "neoforge:add_features");
        write("addon/biome_modifier/test", "nitrogen_internals:add_mob_charge");
        write("addon/biome_modifier/unknown", "neoforge:unsupported");
        var data = prepare();
        assertEquals(3, data.size());
        assertEquals("nitrogen_internals:misspelled", type(data, "addon:bad"));
        assertEquals("nitrogen_internals:add_mob_charge", type(data, "addon:test"));
        assertEquals("neoforge:unsupported", type(data, "addon:unknown"));
    }

    private void write(String path, String type) throws IOException {
        Path file = pack.resolve("data/" + path + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"type\":\"" + type + "\"}");
    }

    private static String type(Map<Identifier, JsonElement> data, String id) {
        return data.get(Identifier.parse(id)).getAsJsonObject().get("type").getAsString();
    }

    private Map<Identifier, JsonElement> prepare() {
        var info = new PackLocationInfo("test", Component.literal("test"), PackSource.DEFAULT, Optional.empty());
        var resources = new PathPackResources(info, pack);
        try (var manager = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(resources))) {
            var listener = new BiomeModifierManager(Identifier.parse("neoforge:custom")::equals);
            return listener.prepare(new PreparableReloadListener.SharedState(manager));
        }
    }
}
