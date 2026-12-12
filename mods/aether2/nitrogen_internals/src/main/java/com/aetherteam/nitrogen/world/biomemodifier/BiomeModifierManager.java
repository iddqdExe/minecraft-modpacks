package com.aetherteam.nitrogen.world.biomemodifier;

import com.aetherteam.nitrogen.Nitrogen;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.biome.v1.BiomeModification;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.StrictJsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

public final class BiomeModifierManager extends SimpleReloadListener<Map<Identifier, JsonElement>> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Nitrogen.MODID, "biome_modifiers");
    private static List<BiomeModificationData> loaded = List.of();
    private static boolean registered = false;
    private final Predicate<Identifier> hasSerializer;

    public BiomeModifierManager() {
        this(id -> NitrogenBiomeModifierSerializers.BIOME_MODIFIER_SERIALIZERS.containsKey(id));
    }

    BiomeModifierManager(Predicate<Identifier> hasSerializer) {
        this.hasSerializer = hasSerializer;
    }

    @Override
    protected Map<Identifier, JsonElement> prepare(PreparableReloadListener.SharedState state) {
        ResourceManager manager = state.resourceManager();
        Map<Identifier, JsonElement> result = new HashMap<>();

        FileToIdConverter primary = FileToIdConverter.json("biome_modifier");
        for (Map.Entry<Identifier, Resource> entry : primary.listMatchingResources(manager).entrySet()) {
            Identifier location = entry.getKey();
            Identifier id = primary.fileToId(location);
            try (Reader reader = entry.getValue().openAsReader()) {
                result.put(id, StrictJsonParser.parse(reader));
            } catch (Exception e) {
                Nitrogen.LOGGER.error("Couldn't parse biome modifier JSON '{}' from '{}'", id, location, e);
            }
        }

        FileToIdConverter legacy = FileToIdConverter.json("neoforge/biome_modifier");
        for (Map.Entry<Identifier, Resource> entry : legacy.listMatchingResources(manager).entrySet()) {
            Identifier location = entry.getKey();
            Identifier id = legacy.fileToId(location);
            if (!result.containsKey(id)) {
                try (Reader reader = entry.getValue().openAsReader()) {
                    JsonElement json = StrictJsonParser.parse(reader);
                    if (!isForeignNeoForgeModifier(json)) result.put(id, json);
                } catch (Exception e) {
                    Nitrogen.LOGGER.error("Couldn't parse legacy biome modifier JSON '{}' from '{}'", id, location, e);
                }
            }
        }

        return result;
    }

    // В общем каталоге лежат и оригинальные neoforge:add_features портов, которые уже
    // добавляют эти объекты через Fabric. Собственные и некорректные типы проверяет codec.
    private boolean isForeignNeoForgeModifier(JsonElement json) {
        JsonElement type = json.isJsonObject() ? json.getAsJsonObject().get("type") : null;
        if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) return false;
        Identifier id = Identifier.tryParse(type.getAsString());
        return id != null && id.getNamespace().equals("neoforge") && !hasSerializer.test(id);
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> prepared, PreparableReloadListener.SharedState state) {
        HolderLookup.Provider registries = state.get(ResourceLoader.REGISTRY_LOOKUP_KEY);
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        Codec<BiomeModificationData> codec = NitrogenBiomeModifierSerializers.BIOME_MODIFIER_SERIALIZERS.byNameCodec()
                .dispatch(BiomeModificationData::codec, Function.identity());

        List<BiomeModificationData> list = new ArrayList<>();
        for (Map.Entry<Identifier, JsonElement> entry : prepared.entrySet()) {
            Identifier id = entry.getKey();
            DataResult<BiomeModificationData> parseResult = codec.parse(ops, entry.getValue());
            parseResult.ifSuccess(list::add)
                    .ifError(err -> Nitrogen.LOGGER.error("Failed to decode biome modifier '{}': {}", id, err.message()));
        }

        loaded = List.copyOf(list);
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(ID, new BiomeModifierManager());
        BiomeModification modification = BiomeModifications.create(Identifier.fromNamespaceAndPath(Nitrogen.MODID, "data_driven"));
        for (ModificationPhase phase : ModificationPhase.values()) {
            modification.add(phase, ctx -> true, (selCtx, modCtx) -> {
                for (BiomeModificationData data : loaded) {
                    if (data.phase() == phase && data.selector().test(selCtx)) {
                        data.modify(selCtx, modCtx);
                    }
                }
            });
        }
    }
}
