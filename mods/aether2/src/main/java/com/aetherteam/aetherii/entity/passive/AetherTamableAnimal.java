package com.aetherteam.aetherii.entity.passive;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;

public abstract class AetherTamableAnimal extends TamableAnimal {
    protected AetherTamableAnimal(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static boolean checkAetherAnimalSpawnRules(EntityType<? extends AetherTamableAnimal> animal, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        return AetherAnimal.canGraze(level, pos);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return AetherAnimal.pastureValue(level, pos);
    }
}
