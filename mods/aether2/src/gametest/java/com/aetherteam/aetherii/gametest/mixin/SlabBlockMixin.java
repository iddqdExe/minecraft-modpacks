package com.aetherteam.aetherii.gametest.mixin;

import com.aetherteam.aetherii.gametest.InteractionGameTests;
import net.minecraft.world.level.block.SlabBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlabBlock.class)
abstract class SlabBlockMixin {
    @Inject(method = "canPlaceLiquid", at = @At("HEAD"))
    private void countLiquidChecks(CallbackInfoReturnable<Boolean> callback) {
        InteractionGameTests.slabChecks++;
    }
}
