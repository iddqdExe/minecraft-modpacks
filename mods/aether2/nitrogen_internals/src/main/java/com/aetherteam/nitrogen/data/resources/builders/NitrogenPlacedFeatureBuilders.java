package com.aetherteam.nitrogen.data.resources.builders;

import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.List;

public class NitrogenPlacedFeatureBuilders {
    public static List<PlacementModifier> commonOrePlacement(int count, PlacementModifier heights) {
        return OrePlacements.commonOrePlacement(count, heights);
    }

    public static List<PlacementModifier> treePlacement(PlacementModifier attempts) {
        // Координаты деревьев уже выбраны генератором Эфира.
        var dryLand = SurfaceWaterDepthFilter.forMaxDepth(0);
        return List.of(attempts, dryLand, PlacementUtils.HEIGHTMAP_OCEAN_FLOOR, BiomeFilter.biome());
    }
}
