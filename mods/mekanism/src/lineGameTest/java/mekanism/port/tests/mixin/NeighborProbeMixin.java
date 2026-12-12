package mekanism.port.tests.mixin;

import mekanism.port.tests.Rig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.NeighborUpdater;
import net.minecraft.world.level.redstone.Orientation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NeighborUpdater.class)
interface NeighborProbeMixin {
    @Inject(method = "executeUpdate", at = @At("HEAD"))
    private static void count(Level level, BlockState state, BlockPos pos, Block from, Orientation orientation,
            boolean piston, CallbackInfo ci) {
        Rig.countUpdate(pos);
    }
}
