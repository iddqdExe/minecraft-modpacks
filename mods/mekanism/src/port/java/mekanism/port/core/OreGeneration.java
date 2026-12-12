package mekanism.port.core;

import mekanism.common.Mekanism;
import mekanism.common.resource.ore.OreType;
import mekanism.common.resource.ore.OreType.OreVeinType;
import mekanism.common.tags.MekanismTags;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Эквивалент шести add_features из MekanismDatapackRegistries. Размещения и кодеки остаются исходными. */
final class OreGeneration {
    private OreGeneration() {}

    static void register() {
        for (var type : OreType.VALUES) {
            for (int vein = 0; vein < type.getBaseConfigs().size(); vein++) {
                add(new OreVeinType(type, vein).name());
            }
        }
        add("salt");
    }

    private static void add(String path) {
        BiomeModifications.addFeature(BiomeSelectors.tag(MekanismTags.Biomes.SPAWN_ORES),
                GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, Mekanism.rl(path)));
    }
}
