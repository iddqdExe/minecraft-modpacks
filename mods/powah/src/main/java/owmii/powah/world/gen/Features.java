package owmii.powah.world.gen;

import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import owmii.powah.Powah;
import owmii.powah.block.Blcks;

public class Features {
    // These are defaults for data-gen
    private static final int poor_uraninite_veins_per_chunk = 8;
    private static final int uraninite_veins_per_chunk = 6;
    private static final int dense_uraninite_veins_per_chunk = 3;
    private static final int dry_ice_veins_per_chunk = 9;

    private static final TagKey<Biome> DRY_ICE_BIOME = TagKey.create(Registries.BIOME, Powah.id("has_dry_ice"));

    public static final ResourceKey<PlacedFeature> PLACED_DRY_ICE = ResourceKey.create(Registries.PLACED_FEATURE, Powah.id("dry_ice"));
    public static final ResourceKey<PlacedFeature> PLACED_URANINITE_POOR = ResourceKey.create(Registries.PLACED_FEATURE,
            Powah.id("uraninite_ore_poor"));
    public static final ResourceKey<PlacedFeature> PLACED_URANINITE = ResourceKey.create(Registries.PLACED_FEATURE, Powah.id("uraninite_ore"));
    public static final ResourceKey<PlacedFeature> PLACED_URANINITE_DENSE = ResourceKey.create(Registries.PLACED_FEATURE,
            Powah.id("uraninite_ore_dense"));

    public static final ResourceKey<Feature> DRY_ICE = ResourceKey.create(Registries.FEATURE, Powah.id("dry_ice"));
    public static final ResourceKey<Feature> URANINITE_POOR = ResourceKey.create(Registries.FEATURE,
            Powah.id("uraninite_ore_poor"));
    public static final ResourceKey<Feature> URANINITE = ResourceKey.create(Registries.FEATURE, Powah.id("uraninite_ore"));
    public static final ResourceKey<Feature> URANINITE_DENSE = ResourceKey.create(Registries.FEATURE,
            Powah.id("uraninite_ore_dense"));

    public static void initFeatures(BootstrapContext<Feature> bootstrap) {

        registerOreFeature(bootstrap, DRY_ICE, Blcks.DRY_ICE, Blcks.DRY_ICE, 17);
        registerOreFeature(bootstrap, URANINITE_POOR, Blcks.URANINITE_ORE_POOR,
                Blcks.DEEPSLATE_URANINITE_ORE_POOR, 5);
        registerOreFeature(bootstrap, URANINITE, Blcks.URANINITE_ORE, Blcks.DEEPSLATE_URANINITE_ORE, 4);
        registerOreFeature(bootstrap, URANINITE_DENSE, Blcks.URANINITE_ORE_DENSE,
                Blcks.DEEPSLATE_URANINITE_ORE_DENSE, 3);

    }

    public static void initPlacedFeatures(BootstrapContext<PlacedFeature> bootstrap) {

        registerPlacedFeature(bootstrap, PLACED_DRY_ICE, DRY_ICE, dry_ice_veins_per_chunk, 64);
        registerPlacedFeature(bootstrap, PLACED_URANINITE_POOR, URANINITE_POOR,
                poor_uraninite_veins_per_chunk, 64);
        registerPlacedFeature(bootstrap, PLACED_URANINITE, URANINITE,
                uraninite_veins_per_chunk, 20);
        registerPlacedFeature(bootstrap, PLACED_URANINITE_DENSE, URANINITE_DENSE,
                dense_uraninite_veins_per_chunk, 0);

    }

    private static void registerOreFeature(BootstrapContext<Feature> bootstrap,
            ResourceKey<Feature> key,
            Supplier<Block> block, Supplier<Block> deepslateBlock,
            int amountPerVein) {
        var target = List.of(
                BlockReplacement.replace(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), block.get().defaultBlockState()),
                BlockReplacement.replace(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), deepslateBlock.get().defaultBlockState()));
        bootstrap.register(key, new OreFeature(target, amountPerVein));
    }

    private static void registerPlacedFeature(BootstrapContext<PlacedFeature> bootstrap,
            ResourceKey<PlacedFeature> key,
            ResourceKey<Feature> configuredId,
            int veinsPerChunk, int maxY) {
        var configuredFeature = bootstrap.lookup(Registries.FEATURE).get(configuredId)
                .orElseThrow();

        var placed = new PlacedFeature(configuredFeature,
                OrePlacements.commonOrePlacement(
                        veinsPerChunk,
                        HeightRangePlacement.uniform(VerticalAnchor.bottom(), VerticalAnchor.absolute(maxY))));
        bootstrap.register(key, placed);
    }

    /**
     * В NeoForge-версии это были biome modifier'ы (data/powah/neoforge/biome_modifier). В Fabric — BiomeModifications;
     * сами фичи (worldgen/feature, worldgen/placed_feature) остаются в данных.
     */
    public static void registerBiomeModifications() {
        var overworld = BiomeSelectors.tag(BiomeTags.IS_OVERWORLD);
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES, PLACED_URANINITE_POOR);
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES, PLACED_URANINITE);
        BiomeModifications.addFeature(overworld, GenerationStep.Decoration.UNDERGROUND_ORES, PLACED_URANINITE_DENSE);
        BiomeModifications.addFeature(BiomeSelectors.tag(DRY_ICE_BIOME), GenerationStep.Decoration.UNDERGROUND_ORES, PLACED_DRY_ICE);
    }
}
