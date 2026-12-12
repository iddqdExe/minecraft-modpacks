package com.aetherteam.nitrogen.world.trunkplacer;

import com.google.common.collect.Lists;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Creates full block log branches in an upwards curving "hooked" pattern.
 */
public class HookedTrunkPlacer extends BaseHookedTrunkPlacer {
    public static final MapCodec<HookedTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec((codec) -> trunkPlacerParts(codec).apply(codec, HookedTrunkPlacer::new));

    public HookedTrunkPlacer(int height, int heightRandA, int heightRandB) {
        super(height, heightRandA, heightRandB);
    }

    @Override
    protected TrunkPlacerType<?> type() {
        return NitrogenTrunkPlacerTypes.HOOKED_TRUNK_PLACER;
    }

    @Override
    public List<FoliagePlacer.FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> blockSetter, RandomSource random, int height, BlockPos pos, TreeFeature tree) {
        List<FoliagePlacer.FoliageAttachment> list = Lists.newArrayList();

        placeBelowTrunkBlock(level, blockSetter, random, pos.below(), tree);

        list.addAll(this.placeVerticalTrunk(level, blockSetter, random, height, pos, tree.trunkProvider().value()));
        list.addAll(this.placeBranches(level, blockSetter, random, height, pos, tree));

        return list;
    }

    @Override
    public boolean isTrunk(WorldGenLevel level, BlockPos pos) {
        return level.isStateAtPosition(pos, (state) -> state.is(BlockTags.LOGS));
    }
}
