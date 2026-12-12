package com.aetherteam.aetherii.entity.passive;

import com.aetherteam.aetherii.AetherIITags;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;

public abstract class AetherAnimal extends Animal {
    protected AetherAnimal(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static boolean checkAetherAnimalSpawnRules(EntityType<? extends AetherAnimal> animal, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        return canGraze(level, pos);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return pastureValue(level, pos);
    }

    static boolean canGraze(LevelAccessor world, BlockPos feet) {
        var ground = world.getBlockState(feet.below());
        return ground.is(AetherIITags.Blocks.AETHER_ANIMALS_SPAWNABLE_ON) && isBrightEnoughToSpawn(world, feet);
    }

    static float pastureValue(LevelReader world, BlockPos feet) {
        if (world.getBlockState(feet.below()).is(AetherIIBlocks.AETHER_GRASS_BLOCK)) return 10;
        return world.getMaxLocalRawBrightness(feet) - 0.5f;
    }
}
