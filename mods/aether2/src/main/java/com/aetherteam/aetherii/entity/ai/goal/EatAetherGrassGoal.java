package com.aetherteam.aetherii.entity.ai.goal;

import com.aetherteam.aetherii.block.AetherIIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.EnumSet;

public class EatAetherGrassGoal extends Goal {
    public static final byte EAT_START_EVENT = 10;
    private final Mob grazer;
    private int remaining;

    public EatAetherGrassGoal(Mob grazer) {
        this.grazer = grazer;
        setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE, Flag.LOOK));
    }

    private BlockPos food() {
        var feet = grazer.blockPosition();
        var level = grazer.level();
        if (level.getBlockState(feet).is(BlockTags.EDIBLE_FOR_SHEEP)) return feet;
        var turf = feet.below();
        return level.getBlockState(turf).is(AetherIIBlocks.AETHER_GRASS_BLOCK) ? turf : null;
    }

    @Override
    public boolean canUse() {
        int interval = grazer.isBaby() ? 50 : 1000;
        return grazer.getRandom().nextInt(interval) == 0 && food() != null;
    }

    @Override
    public void start() {
        remaining = adjustedTickDelay(40);
        grazer.level().broadcastEntityEvent(grazer, EAT_START_EVENT);
        grazer.getNavigation().stop();
    }

    @Override
    public void stop() {
        remaining = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return remaining != 0;
    }

    public int getEatAnimationTick() {
        return remaining;
    }

    @Override
    public void tick() {
        if (remaining == 0 || --remaining != adjustedTickDelay(4)) return;
        // К моменту укуса еда могла исчезнуть.
        var pos = food();
        if (pos == null || !(grazer.level() instanceof ServerLevel level)) return;
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            if (pos.equals(grazer.blockPosition())) {
                level.destroyBlock(pos, false);
            } else {
                level.levelEvent(2001, pos, Block.getId(AetherIIBlocks.AETHER_GRASS_BLOCK.defaultBlockState()));
                level.setBlock(pos, AetherIIBlocks.AETHER_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        grazer.ate();
    }
}
