package com.aetherteam.aetherii.world.feature;

import java.util.HashSet;
import java.util.Set;
import java.util.Comparator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.MapCodec;
import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.world.feature.configuration.AetherLakeConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

@SuppressWarnings("deprecation")
public record AetherLakeFeature(AetherLakeConfiguration config) implements Feature {
    public static final MapCodec<AetherLakeFeature> CODEC =
            AetherLakeConfiguration.CODEC.xmap(AetherLakeFeature::new, AetherLakeFeature::config);
    // Порядок обхода определяет, на каких участках берега сработает случайная замена грунта.
    private static final Comparator<BlockPos> COLUMN_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getX)
            .thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY);

    @Override
    public MapCodec<AetherLakeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel world, ChunkGenerator generator, RandomSource rng, BlockPos origin) {
        BlockPos base = origin.below(4);
        if (base.getY() <= world.getMinY()) return false;
        Set<BlockPos> cavity = new HashSet<>();
        int count = rng.nextIntBetweenInclusive(4, 7);
        for (int n = 0; n < count; n++) carve(cavity, base, rng);

        var fill = config.fluid().getState(world, rng, base);
        int surface = origin.getY();
        if (!sealed(world, cavity, fill, surface)) return false;
        var ordered = cavity.stream().sorted(COLUMN_ORDER).toList();
        var air = Blocks.CAVE_AIR.defaultBlockState();
        for (var cell : ordered) {
            if (protectedAt(world, cell)) continue;
            boolean submerged = cell.getY() < surface;
            world.setBlock(cell, submerged ? fill : air, Block.UPDATE_CLIENTS);
            if (!submerged) {
                world.scheduleTick(cell, air.getBlock(), 0);
                markAboveForPostProcessing(world, cell);
            }
        }
        for (var cell : ordered) dressShore(world, rng, cell.below());
        if (fill.getFluidState().is(FluidTags.WATER)) {
            for (var cell : BlockPos.betweenClosed(origin, origin.offset(15, 0, 15))) {
                if (world.getBiome(cell).value().shouldFreeze(world, cell, false) && !protectedAt(world, cell)) {
                    world.setBlock(cell, AetherIIBlocks.ARCTIC_ICE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    private static boolean protectedAt(WorldGenLevel world, BlockPos cell) {
        return world.getBlockState(cell).is(BlockTags.FEATURES_CANNOT_REPLACE);
    }

    private static boolean sealed(WorldGenLevel world, Set<BlockPos> cavity, BlockState fill, int surface) {
        Set<BlockPos> boundary = new HashSet<>();
        for (var cell : cavity) {
            for (var face : Direction.values()) {
                var outside = cell.relative(face);
                if (cavity.contains(outside) || !boundary.add(outside)) continue;
                var state = world.getBlockState(outside);
                boolean leak = outside.getY() < surface ? state != fill && !state.isSolid() : state.liquid();
                if (leak) return false;
            }
        }
        return true;
    }

    private void dressShore(WorldGenLevel world, RandomSource rng, BlockPos bottom) {
        if (world.getBlockState(bottom).is(AetherIITags.Blocks.AETHER_GROUND_BLOCKS)) replaceSoil(world, rng, bottom);
        if (!rng.nextBoolean()) return;
        for (var side : Direction.Plane.HORIZONTAL) {
            var edge = bottom.relative(side);
            var state = world.getBlockState(edge);
            boolean rock = state.is(AetherIITags.Blocks.AETHER_UNDERGROUND_BLOCKS);
            if (!rock && !state.is(AetherIITags.Blocks.AETHER_GROUND_BLOCKS)) continue;
            if ((rock || world.getBlockState(edge.above()).liquid()) && rng.nextInt(3) == 0) continue;
            replaceSoil(world, rng, edge);
        }
    }

    private void replaceSoil(WorldGenLevel world, RandomSource rng, BlockPos pos) {
        world.setBlock(pos, config.top().getState(world, rng, pos), Block.UPDATE_CLIENTS);
    }

    // Размеры и смещения выбираются в два прохода для совместимости с seed Эфира.
    private double fraction(RandomSource rng, boolean radius) {
        boolean bias = rng.nextInt(3) == 0;
        double sample = rng.nextDouble();
        if (!bias) return sample;
        return 0.5 + sample / (radius ? config.shrinkScale().sample(rng) : 2);
    }

    private record Axis(double center, double radius) {
        double distance(int coordinate) {
            double unit = (coordinate - center) / radius;
            return unit * unit;
        }
    }

    private Axis axis(RandomSource rng, double radius, int midpoint, int margin) {
        double offset = margin + radius;
        return new Axis(fraction(rng, false) * (2 * (midpoint - offset)) + offset, radius);
    }

    private void carve(Set<BlockPos> result, BlockPos base, RandomSource rng) {
        double rx = 1.5 + 3 * fraction(rng, true);
        double ry = 1 + 2 * fraction(rng, true);
        double rz = 1.5 + 3 * fraction(rng, true);
        var east = axis(rng, rx, 8, 1);
        var up = axis(rng, ry, 4, 2);
        var south = axis(rng, rz, 8, 1);
        for (var p : BlockPos.betweenClosed(1, 1, 1, 14, 6, 14)) {
            if (east.distance(p.getX()) + up.distance(p.getY()) + south.distance(p.getZ()) < 1) {
                result.add(base.offset(p));
            }
        }
    }
}
