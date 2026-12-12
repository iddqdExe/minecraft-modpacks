package rearth.oritech.init.world;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import rearth.oritech.Oritech;

/**
 * Порт: размещение фич в биомах через BiomeModifications Fabric. Повторяет 9 файлов
 * data/oritech/neoforge/biome_modifier/*.json оригинала (тип neoforge:add_features).
 */
public final class BiomeModifierContent {
    private BiomeModifierContent() {
    }

    public static void register() {
        add("oil_spring", "is_overworld", GenerationStep.Decoration.LAKES);
        add("oil_spring_desert", "has_structure/desert_pyramid", GenerationStep.Decoration.LAKES);
        add("ore_nickel", "is_overworld", GenerationStep.Decoration.UNDERGROUND_ORES);
        add("ore_platinum", "is_overworld", GenerationStep.Decoration.UNDERGROUND_ORES);
        add("ore_platinum_end", "is_end", GenerationStep.Decoration.UNDERGROUND_ORES);
        add("resource_node_common", "is_overworld", GenerationStep.Decoration.TOP_LAYER_MODIFICATION);
        add("resource_node_other", "is_overworld", GenerationStep.Decoration.TOP_LAYER_MODIFICATION);
        add("resource_node_rare", "is_overworld", GenerationStep.Decoration.TOP_LAYER_MODIFICATION);
        add("uranium_patch", "is_overworld", GenerationStep.Decoration.UNDERGROUND_ORES);
    }

    private static void add(String placedFeature, String minecraftBiomeTag, GenerationStep.Decoration step) {
        var biomes = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace(minecraftBiomeTag));
        BiomeModifications.addFeature(BiomeSelectors.tag(biomes), step, ResourceKey.create(Registries.PLACED_FEATURE, Oritech.id(placedFeature)));
    }
}
